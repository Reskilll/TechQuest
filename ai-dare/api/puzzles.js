// GET|POST /api/puzzles
// Generates a fresh set of puzzles so no two players get the same one.
// Never throws, never returns 500. On any failure it returns a hardcoded set
// with source:"fallback".

const MODEL = process.env.OPENROUTER_MODEL || 'openai/gpt-4o-mini';
const ENDPOINT = 'https://openrouter.ai/api/v1/chat/completions';
const TIMEOUT_MS = 4000;
const WANT = 5;
const MAX_Q_LEN = 40;

const FALLBACK = [
  { question: '2, 4, 8, 16, ?', options: ['24', '32', '30', '20'], correct: 1 },
  { question: '1, 1, 2, 3, 5, 8, ?', options: ['11', '12', '13', '14'], correct: 2 },
  { question: '3, 6, 11, 18, ?', options: ['27', '25', '24', '29'], correct: 0 },
  { question: 'If A > B and B > C, then', options: ['A > C', 'C > A', 'A = C', 'unknown'], correct: 0 },
  { question: '1, 4, 9, 16, ?', options: ['20', '24', '25', '36'], correct: 2 }
];

/* The model gravitates hard toward the same handful of classics (2,4,8,16 and
 * Fibonacci every single time). Forcing a distinct random category per slot,
 * plus a random numeric range, is what actually breaks the repetition. */
const CATEGORIES = [
  'an arithmetic sequence with an unusual step (not 2, not 5)',
  'a geometric sequence (doubling, tripling, or halving)',
  'a Fibonacci-style sequence where each term is the sum of the previous two',
  'a sequence of perfect squares',
  'a sequence of triangular numbers (1, 3, 6, 10, ...)',
  'a sequence where the step itself grows each time',
  'an alternating sequence that adds then subtracts the same two steps',
  'a sequence of prime numbers',
  'a letter sequence listing at least 4 letters, e.g. B, D, F, H, ? (options must be single letters)',
  'an odd-one-out question over four numbers',
  'a one-line syllogism about categories',
  'a one-line deduction about ordering or comparison',
  'a simple parity or even/odd reasoning question',
  'a sequence built by multiplying then adding a constant',
  'a countdown sequence with a shrinking step',
  'a one-line question about which of two things is larger or smaller'
];

function pickCategories(n) {
  const pool = CATEGORIES.slice();
  const picked = [];
  while (picked.length < n && pool.length) {
    picked.push(pool.splice(Math.floor(Math.random() * pool.length), 1)[0]);
  }
  return picked;
}

const SYSTEM_PROMPT = [
  'You write quick-fire puzzles for a 60 second arcade game at a phone launch event.',
  `Produce exactly ${WANT} puzzles: mostly number sequences, plus one or two one-line logic questions.`,
  `Every question must be under ${MAX_Q_LEN} characters and solvable in a few seconds.`,
  'Each puzzle has exactly 4 short options. Exactly one is correct.',
  'Options must be distinct. Wrong options must be plausible, not absurd.',
  '"correct" is the 0-based index of the right option.',
  'Double-check every answer key before returning it. A wrong key ruins the game.',
  'Do NOT use operator-precedence arithmetic questions (like "3+5*2"). They are error-prone.',
  'Prefer clean sequences: arithmetic, geometric, Fibonacci, squares.',
  'Any sequence question MUST list at least 4 terms before the "?", so the rule is unambiguous.',
  'Never ask clock/time arithmetic. Never ask a sequence with more than one valid continuation.',
  'Return ONLY valid JSON, no markdown fences, no preamble:',
  '{"puzzles":[{"question":"<short>","options":["","","",""],"correct":0}]}'
].join('\n');

/* ---------- helpers ---------- */

function stripFences(raw) {
  let s = String(raw || '').trim();
  s = s.replace(/^\s*```(?:json|JSON)?\s*/, '').replace(/\s*```\s*$/, '');
  const start = s.indexOf('{');
  const end = s.lastIndexOf('}');
  if (start !== -1 && end !== -1 && end > start) s = s.slice(start, end + 1);
  return s.trim();
}

/* ---------- answer-key verification ----------
 * The model is confidently wrong often enough that a structural check is not
 * enough — a bad key means the player taps the right answer and is told they
 * are wrong. Where the answer is independently computable, we recompute it:
 * fix the index if the true answer is present, drop the puzzle if it is not.
 */

// Tiny recursive-descent arithmetic parser. No eval, no Function.
function evalArithmetic(expr) {
  const tokens = expr.match(/\d+\.?\d*|[+\-*/()]/g);
  if (!tokens) return null;

  let pos = 0;
  const peek = () => tokens[pos];

  function parseExpr() {
    let left = parseTerm();
    if (left === null) return null;
    while (peek() === '+' || peek() === '-') {
      const op = tokens[pos++];
      const right = parseTerm();
      if (right === null) return null;
      left = op === '+' ? left + right : left - right;
    }
    return left;
  }

  function parseTerm() {
    let left = parseFactor();
    if (left === null) return null;
    while (peek() === '*' || peek() === '/') {
      const op = tokens[pos++];
      const right = parseFactor();
      if (right === null) return null;
      if (op === '/' && right === 0) return null;
      left = op === '*' ? left * right : left / right;
    }
    return left;
  }

  function parseFactor() {
    if (peek() === '-') { pos++; const v = parseFactor(); return v === null ? null : -v; }
    if (peek() === '(') {
      pos++;
      const v = parseExpr();
      if (peek() !== ')') return null;
      pos++;
      return v;
    }
    const t = peek();
    if (t === undefined || !/^\d/.test(t)) return null;
    pos++;
    return parseFloat(t);
  }

  const value = parseExpr();
  return pos === tokens.length && Number.isFinite(value) ? value : null;
}

function isPrime(n) {
  if (!Number.isInteger(n) || n < 2) return false;
  for (let i = 2; i * i <= n; i++) if (n % i === 0) return false;
  return true;
}

function nextPrime(n) {
  let c = Math.floor(n) + 1;
  while (!isPrime(c)) c++;
  return c;
}

// Continue a numeric sequence, but only when one rule fits every term.
function nextInSequence(nums) {
  if (nums.length < 3) return null;
  const last = nums[nums.length - 1];

  // arithmetic: constant difference
  const d = nums[1] - nums[0];
  if (nums.every((n, i) => i === 0 || n - nums[i - 1] === d)) return last + d;

  // geometric: constant ratio
  if (nums[0] !== 0) {
    const r = nums[1] / nums[0];
    if (nums.every((n, i) => i === 0 || (nums[i - 1] !== 0 && n / nums[i - 1] === r))) return last * r;
  }

  // Fibonacci-like
  if (nums.length >= 4 && nums.every((n, i) => i < 2 || n === nums[i - 1] + nums[i - 2])) {
    return last + nums[nums.length - 2];
  }

  // alternating: two steps repeating, e.g. 9, 13, 11, 15 (+4, -2, +4)
  if (nums.length >= 4) {
    const steps = nums.slice(1).map((n, i) => n - nums[i]);
    if (steps.length >= 3 && steps.every((v, i) => i < 2 || v === steps[i - 2])) {
      return last + steps[steps.length - 2];
    }
  }

  // consecutive primes
  if (nums.length >= 3 && nums.every(isPrime)) {
    const consecutive = nums.every((n, i) => i === 0 || nextPrime(nums[i - 1]) === n);
    if (consecutive) return nextPrime(last);
  }

  // quadratic: constant second difference
  if (nums.length >= 4) {
    const first = nums.slice(1).map((n, i) => n - nums[i]);
    const second = first[1] - first[0];
    if (first.every((n, i) => i === 0 || n - first[i - 1] === second)) {
      return last + first[first.length - 1] + second;
    }
  }

  return null;
}

// Letter sequences (A, C, E, G -> I). Only trusted when every option is a
// single letter, so logic questions like "If A > B and B > C" are left alone.
function nextLetter(question, options) {
  if (!options.every((o) => /^[A-Za-z]$/.test(o))) return null;

  const letters = (question.toUpperCase().match(/\b[A-Z]\b/g) || []);
  if (letters.length < 3) return null;

  const codes = letters.map((c) => c.charCodeAt(0));
  const d = codes[1] - codes[0];
  if (d === 0) return null;
  if (!codes.every((n, i) => i === 0 || n - codes[i - 1] === d)) return null;

  const next = codes[codes.length - 1] + d;
  if (next < 65 || next > 90) return null;
  return String.fromCharCode(next);
}

// Returns the computable answer for a question, or null if we cannot be sure.
function solve(question, options) {
  // an arithmetic expression anywhere in the text, e.g. "What is 3+5*2?"
  const expr = question.match(/\d+\s*(?:[+\-*/]\s*\d+\s*)+/);
  if (expr && /[+\-*/]/.test(expr[0])) {
    const value = evalArithmetic(expr[0]);
    if (value !== null) return value;
  }

  // otherwise treat a run of numbers as a sequence to continue
  const nums = (question.match(/-?\d+\.?\d*/g) || []).map(Number);
  if (nums.length >= 3 && nums.every(Number.isFinite)) {
    const n = nextInSequence(nums);
    if (n !== null) return n;
  }

  return nextLetter(question, options);
}

// Does this question ask to continue a sequence? Used to decide whether an
// unverifiable answer is acceptable. "Which number is odd: 42, 54, 67, 80?"
// lists numbers but is not a continuation, so it is left alone.
function asksForContinuation(question) {
  const numbers = (question.match(/-?\d+\.?\d*/g) || []).length;
  if (numbers < 3) return false;
  if (/,\s*\?/.test(question)) return true;
  return /next|comes after|follows|continue|finish the sequence/i.test(question);
}

// index of the option equal to `value` (numeric or textual), or -1
function indexOfValue(options, value) {
  if (typeof value === 'string') {
    return options.findIndex((o) => String(o).trim().toUpperCase() === value.toUpperCase());
  }
  return options.findIndex((o) => {
    const n = parseFloat(String(o).replace(/[^0-9.\-]/g, ''));
    return Number.isFinite(n) && Math.abs(n - value) < 1e-9;
  });
}

// drop anything malformed rather than trying to repair it
function sanitize(list) {
  if (!Array.isArray(list)) return [];
  const out = [];

  for (const item of list) {
    if (!item || typeof item !== 'object') continue;

    const question = typeof item.question === 'string' ? item.question.trim() : '';
    if (!question || question.length > MAX_Q_LEN) continue;

    if (!Array.isArray(item.options) || item.options.length !== 4) continue;

    const options = item.options.map((o) => (typeof o === 'string' ? o.trim() : String(o ?? '').trim()));
    if (options.some((o) => !o || o.length > 24)) continue;
    if (new Set(options.map((o) => o.toLowerCase())).size !== 4) continue;

    let correct = Number(item.correct);
    if (!Number.isInteger(correct) || correct < 0 || correct > 3) continue;

    // verify the key wherever the answer is independently computable
    const truth = solve(question, options);
    if (truth !== null) {
      const truthIndex = indexOfValue(options, truth);
      if (truthIndex === -1) continue;      // right answer isn't even an option
      correct = truthIndex;                 // silently repair a mis-keyed index
    } else if (asksForContinuation(question)) {
      // it claims to be a sequence but no single rule fits, so its answer is
      // unprovable or ambiguous — never ship it
      continue;
    }

    out.push({ question, options, correct });
    if (out.length === WANT) break;
  }

  return out;
}

/* ---------- handler ---------- */

export default async function handler(req, res) {
  res.setHeader('Cache-Control', 'no-store');

  const send = (puzzles, source) => res.status(200).json({ puzzles, source });

  try {
    const key = process.env.OPENROUTER_API_KEY;
    if (!key) return send(FALLBACK, 'fallback');

    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), TIMEOUT_MS);

    let upstream;
    try {
      upstream = await fetch(ENDPOINT, {
        method: 'POST',
        signal: controller.signal,
        headers: {
          Authorization: `Bearer ${key}`,
          'Content-Type': 'application/json',
          'X-Title': 'AI DARE'
        },
        body: JSON.stringify({
          model: MODEL,
          temperature: 0.85,
          max_tokens: 700,
          messages: [
            { role: 'system', content: SYSTEM_PROMPT },
            {
              role: 'user',
              content: [
                `Generate exactly ${WANT} puzzles, one per category, in this order:`,
                ...pickCategories(WANT).map((c, i) => `${i + 1}. ${c}`),
                '',
                // random starting range stops it reaching for 2, 4, 8, 16 every time
                `Start sequences from varied values, roughly in the ${2 + Math.floor(Math.random() * 40)}-${60 + Math.floor(Math.random() * 90)} range where it makes sense.`,
                `Session nonce: ${Math.random().toString(36).slice(2)}-${Date.now()}.`
              ].join('\n')
            }
          ]
        })
      });
    } finally {
      clearTimeout(timer);
    }

    if (!upstream || !upstream.ok) return send(FALLBACK, 'fallback');

    const data = await upstream.json();
    const raw = data?.choices?.[0]?.message?.content;
    if (!raw) return send(FALLBACK, 'fallback');

    let parsed;
    try { parsed = JSON.parse(stripFences(raw)); }
    catch (_) { return send(FALLBACK, 'fallback'); }

    const clean = sanitize(parsed?.puzzles);
    if (!clean.length) return send(FALLBACK, 'fallback');

    return send(clean, 'ai');
  } catch (_) {
    return send(FALLBACK, 'fallback');
  }
}
