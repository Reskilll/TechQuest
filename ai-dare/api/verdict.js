// POST /api/verdict
// Returns AI-written result copy for an already-decided persona.
// Never throws, never returns 500. On any failure it returns a hardcoded
// fallback with source:"fallback" so the client keeps its own persona copy.

const MODEL = process.env.OPENROUTER_MODEL || 'openai/gpt-4o-mini';
const ENDPOINT = 'https://openrouter.ai/api/v1/chat/completions';
const TIMEOUT_MS = 4000;

const FALLBACK = {
  strength: 'You finished the run under pressure.',
  weakness: 'Consistency across all three axes.',
  verdict: 'Solid attempt. The clock took as many points as the questions did.',
  tip: 'Run it again — knowing the format is worth a large chunk of score.'
};

const SYSTEM_PROMPT = [
  'You are a sharp, funny arcade announcer at a phone launch event.',
  "The player's persona has already been decided. Do NOT change it, rename it, or suggest a different one.",
  'Write about THIS persona using THEIR numbers. Reference their actual stats, not generic praise.',
  'Be punchy and playful. Never insulting.',
  'Return ONLY valid JSON, no markdown fences, no preamble:',
  '{"strength":"<max 10 words>","weakness":"<max 10 words>","verdict":"<one witty line, max 16 words>","tip":"<one actionable tip citing a real number from their stats, max 18 words>"}'
].join('\n');

/* ---------- helpers ---------- */

function num(v, fallback) {
  const n = Number(v);
  return Number.isFinite(n) ? n : fallback;
}

function readBody(req) {
  const b = req.body;
  if (!b) return {};
  if (typeof b === 'object') return b;
  try { return JSON.parse(b); } catch (_) { return {}; }
}

// remove ```json ... ``` wrappers and any prose around the object
function stripFences(raw) {
  let s = String(raw || '').trim();
  s = s.replace(/^\s*```(?:json|JSON)?\s*/, '').replace(/\s*```\s*$/, '');
  const start = s.indexOf('{');
  const end = s.lastIndexOf('}');
  if (start !== -1 && end !== -1 && end > start) s = s.slice(start, end + 1);
  return s.trim();
}

function clampWords(value, max) {
  if (typeof value !== 'string') return '';
  const parts = value.trim().replace(/\s+/g, ' ').split(' ').filter(Boolean);
  if (!parts.length) return '';
  return parts.slice(0, max).join(' ');
}

function buildPrompt(s) {
  return [
    `Persona (already decided, keep it): ${s.persona}`,
    `Total score: ${s.totalScore} out of 1000`,
    `Axes 0-100 — reaction: ${s.reaction}, memory: ${s.memory}, logic: ${s.logic}`,
    `Average reaction: ${s.avgReactionMs}ms, fastest single reaction: ${s.fastestMs}ms`,
    `Answers: ${s.correctCount} correct, ${s.wrongCount} wrong`,
    `Total time played: ${s.totalTimeSec}s`,
    '',
    'Write the JSON now.'
  ].join('\n');
}

/* ---------- handler ---------- */

export default async function handler(req, res) {
  res.setHeader('Cache-Control', 'no-store');

  const send = (payload, source) =>
    res.status(200).json({ ...payload, source });

  try {
    const key = process.env.OPENROUTER_API_KEY;
    if (!key) return send(FALLBACK, 'fallback');
    if (req.method !== 'POST') return send(FALLBACK, 'fallback');

    const b = readBody(req);
    const stats = {
      persona: typeof b.persona === 'string' && b.persona.trim() ? b.persona.trim().slice(0, 60) : 'Unknown',
      reaction: num(b.reaction, 0),
      memory: num(b.memory, 0),
      logic: num(b.logic, 0),
      totalScore: num(b.totalScore, 0),
      avgReactionMs: num(b.avgReactionMs, 0),
      fastestMs: num(b.fastestMs, 0),
      correctCount: num(b.correctCount, 0),
      wrongCount: num(b.wrongCount, 0),
      totalTimeSec: num(b.totalTimeSec, 0)
    };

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
          temperature: 0.9,
          max_tokens: 300,
          messages: [
            { role: 'system', content: SYSTEM_PROMPT },
            { role: 'user', content: buildPrompt(stats) }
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

    const out = {
      strength: clampWords(parsed.strength, 10),
      weakness: clampWords(parsed.weakness, 10),
      verdict: clampWords(parsed.verdict, 16),
      tip: clampWords(parsed.tip, 18)
    };

    // partial results are treated as failure — the client's fallback is better
    if (!out.strength || !out.weakness || !out.verdict || !out.tip) {
      return send(FALLBACK, 'fallback');
    }

    return send(out, 'ai');
  } catch (_) {
    return send(FALLBACK, 'fallback');
  }
}
