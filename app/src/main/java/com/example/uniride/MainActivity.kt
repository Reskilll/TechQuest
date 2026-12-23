package com.example.uniride

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.example.uniride.ui.theme.UniRIDETheme
import kotlin.math.roundToInt

data class Ride(
    val provider: String,
    val rideType: String,
    val price: Int,
    val eta: Int,
    val duration: Int,
    val cheapest: Boolean = false
)

data class Passenger(
    val name: String,
    var dropIndex: Int
)

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            UniRIDETheme {
                UniRideApp()
            }
        }
    }
}

@Composable
fun UniRideApp() {

    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "home"
    ) {

        /* ---------------- HOME ---------------- */

        composable("home") {

            HomeScreen(
                onCompare = {
                    navController.navigate("rideType")
                }
            )
        }


        /* ---------------- RIDE TYPE ---------------- */

        composable("rideType") {

            RideTypeScreen(
                onRideSelected = { type ->

                    if (type == "Cab" || type == "Cab XL") {

                        // Pool option only appears for cabs
                        navController.navigate("poolChoice/$type")

                    } else {

                        navController.navigate("comparison/$type/regular")
                    }
                }
            )
        }


        /* ---------------- REGULAR / POOL CHOICE ---------------- */

        composable(
            route = "poolChoice/{type}",
            arguments = listOf(
                navArgument("type") {
                    type = NavType.StringType
                }
            )
        ) { entry ->

            val type =
                entry.arguments?.getString("type") ?: "Cab"

            PoolChoiceScreen(

                rideType = type,

                onRegular = {
                    navController.navigate("comparison/$type/regular")
                },

                onPool = {
                    navController.navigate("poolSetup/$type")
                }
            )
        }


        /* ---------------- POOL SETUP ---------------- */

        composable(
            route = "poolSetup/{type}",
            arguments = listOf(
                navArgument("type") {
                    type = NavType.StringType
                }
            )
        ) { entry ->

            val type =
                entry.arguments?.getString("type") ?: "Cab"

            PoolSetupScreen(

                rideType = type,

                onContinue = {
                    navController.navigate("comparison/$type/pool")
                }
            )
        }


        /* ---------------- COMPARISON ---------------- */

        composable(
            route = "comparison/{type}/{mode}",
            arguments = listOf(
                navArgument("type") {
                    type = NavType.StringType
                },
                navArgument("mode") {
                    type = NavType.StringType
                }
            )
        ) { entry ->

            val type =
                entry.arguments?.getString("type") ?: "Bike"

            val mode =
                entry.arguments?.getString("mode") ?: "regular"

            ComparisonScreen(

                rideType = type,

                isPool = mode == "pool",

                onRideSelected = { ride ->

                    navController.navigate(
                        "details/${ride.provider}/${ride.price}/${ride.rideType}"
                    )
                }
            )
        }


        /* ---------------- DETAILS ---------------- */

        composable(
            route = "details/{provider}/{price}/{rideType}"
        ) { entry ->

            val provider =
                entry.arguments?.getString("provider") ?: "Rapido"

            val price =
                entry.arguments?.getString("price") ?: "82"

            val rideType =
                entry.arguments?.getString("rideType") ?: "Bike"

            RideDetailsScreen(

                provider = provider,
                price = price,
                rideType = rideType,

                onBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}


/* ============================================================
   HOME SCREEN
   ============================================================ */

@Composable
fun HomeScreen(
    onCompare: () -> Unit
) {

    var destination by remember {
        mutableStateOf("")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF7F8FC))
            .padding(20.dp)
    ) {

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "UniRIDE",
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF20243A)
        )

        Text(
            text = "📍 Hyderabad",
            fontSize = 14.sp,
            color = Color.Gray
        )

        Spacer(modifier = Modifier.height(35.dp))

        Text(
            text = "Where are you going?",
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF20243A)
        )

        Spacer(modifier = Modifier.height(20.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color.White
            )
        ) {

            Column(
                modifier = Modifier.padding(18.dp)
            ) {

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Icon(
                        Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = Color(0xFF3949AB)
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {

                        Text(
                            "FROM",
                            fontSize = 11.sp,
                            color = Color.Gray
                        )

                        Text(
                            "Current location",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(modifier = Modifier.height(15.dp))

                HorizontalDivider()

                Spacer(modifier = Modifier.height(15.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Icon(
                        Icons.Default.Search,
                        contentDescription = null,
                        tint = Color(0xFF3949AB)
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(
                        modifier = Modifier.weight(1f)
                    ) {

                        Text(
                            "TO",
                            fontSize = 11.sp,
                            color = Color.Gray
                        )

                        OutlinedTextField(
                            value = destination,
                            onValueChange = {
                                destination = it
                            },
                            placeholder = {
                                Text("Enter destination")
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedBorderColor = Color.Transparent,
                                focusedBorderColor = Color.Transparent
                            )
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(25.dp))

        Button(
            onClick = onCompare,
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
            shape = RoundedCornerShape(16.dp)
        ) {

            Text(
                text = "COMPARE RIDES",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(35.dp))

        Text(
            text = "Recent places",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(15.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            RecentPlace("🏠", "Home")
            RecentPlace("🎓", "College")
            RecentPlace("🚇", "Metro")
        }
    }
}


@Composable
fun RecentPlace(
    icon: String,
    name: String
) {

    Card(
        modifier = Modifier
            .width(105.dp)
            .height(75.dp),
        shape = RoundedCornerShape(16.dp)
    ) {

        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Text(
                icon,
                fontSize = 22.sp
            )

            Text(
                name,
                fontSize = 13.sp
            )
        }
    }
}


/* ============================================================
   RIDE TYPE
   ============================================================ */

@Composable
fun RideTypeScreen(
    onRideSelected: (String) -> Unit
) {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF7F8FC))
            .padding(20.dp)
    ) {

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            "What are you riding?",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            "Choose a ride type to compare prices",
            color = Color.Gray
        )

        Spacer(modifier = Modifier.height(25.dp))

        val rides = listOf(
            "🏍️" to "Bike",
            "🛵" to "Scooty",
            "🛺" to "Auto",
            "🚕" to "Cab",
            "🚙" to "Cab XL"
        )

        rides.forEach { (icon, name) ->

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .clickable {
                        onRideSelected(name)
                    },
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                )
            ) {

                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Text(
                        icon,
                        fontSize = 32.sp
                    )

                    Spacer(modifier = Modifier.width(18.dp))

                    Column {

                        Text(
                            name,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            "Compare Uber • Ola • Rapido",
                            color = Color.Gray,
                            fontSize = 13.sp
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Icon(
                        Icons.Default.ChevronRight,
                        contentDescription = null
                    )
                }
            }
        }
    }
}


/* ============================================================
   REGULAR / POOL CHOICE
   ============================================================ */

@Composable
fun PoolChoiceScreen(
    rideType: String,
    onRegular: () -> Unit,
    onPool: () -> Unit
) {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF7F8FC))
            .padding(20.dp)
    ) {

        Spacer(modifier = Modifier.height(25.dp))

        Text(
            "Choose your $rideType",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            "Select how you want to travel",
            color = Color.Gray
        )

        Spacer(modifier = Modifier.height(30.dp))

        RideModeCard(
            icon = "🚕",
            title = "Regular Ride",
            subtitle = "Private ride with no shared stops",
            onClick = onRegular
        )

        Spacer(modifier = Modifier.height(15.dp))

        RideModeCard(
            icon = "👥",
            title = "Pool / Shared Ride",
            subtitle = "Add stops and split the fare fairly",
            onClick = onPool
        )
    }
}


@Composable
fun RideModeCard(
    icon: String,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                onClick()
            },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 3.dp
        )
    ) {

        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Text(
                icon,
                fontSize = 36.sp
            )

            Spacer(modifier = Modifier.width(18.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {

                Text(
                    title,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(5.dp))

                Text(
                    subtitle,
                    color = Color.Gray,
                    fontSize = 13.sp
                )
            }

            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null
            )
        }
    }
}


/* ============================================================
   POOL SETUP
   ============================================================ */

@Composable
fun PoolSetupScreen(
    rideType: String,
    onContinue: () -> Unit
) {

    val stops = remember {
        mutableStateListOf<String>()
    }

    val passengers = remember {
        mutableStateListOf(
            Passenger("You", 1)
        )
    }

    var newStop by remember {
        mutableStateOf("")
    }

    var newPassenger by remember {
        mutableStateOf("")
    }

    var showPassengerField by remember {
        mutableStateOf(false)
    }

    /*
     * Route positions:
     *
     * 0 = Current location
     * 1...n = stops
     * n+1 = final destination
     *
     * For this prototype, each route segment is treated as
     * one distance unit.
     *
     * Later, a Maps/routing API can replace this with
     * actual road distances.
     */

    val routePoints = listOf(
        "Current location"
    ) + stops.toList() + listOf("Final destination")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF7F8FC))
    ) {

        Column(
            modifier = Modifier.padding(20.dp)
        ) {

            Text(
                "Plan your shared ride",
                fontSize = 27.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                "$rideType • Pool",
                color = Color.Gray
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                "YOUR ROUTE",
                fontSize = 12.sp,
                color = Color.Gray,
                fontWeight = FontWeight.Bold
            )
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(
                horizontal = 20.dp,
                vertical = 5.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            item {

                RoutePointCard(
                    icon = "📍",
                    label = "Pickup",
                    place = "Current location"
                )
            }

            items(
                items = stops,
                key = { it.hashCode() }
            ) { stop ->

                RoutePointCard(
                    icon = "🛑",
                    label = "Stop",
                    place = stop
                )
            }

            item {

                RoutePointCard(
                    icon = "🏁",
                    label = "Destination",
                    place = "Final destination"
                )
            }

            item {

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    "ADD STOPS",
                    fontSize = 12.sp,
                    color = Color.Gray,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    OutlinedTextField(
                        value = newStop,
                        onValueChange = {
                            newStop = it
                        },
                        modifier = Modifier.weight(1f),
                        placeholder = {
                            Text("Add another stop")
                        },
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(
                        onClick = {

                            if (newStop.isNotBlank()) {

                                stops.add(newStop.trim())
                                newStop = ""
                            }
                        }
                    ) {

                        Icon(
                            Icons.Default.AddCircle,
                            contentDescription = "Add stop"
                        )
                    }
                }
            }

            item {

                Spacer(modifier = Modifier.height(15.dp))

                Text(
                    "PASSENGERS",
                    fontSize = 12.sp,
                    color = Color.Gray,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(8.dp))
            }

            items(
                passengers
            ) { passenger ->

                PassengerCard(
                    passenger = passenger,
                    routePoints = routePoints
                )
            }

            item {

                if (showPassengerField) {

                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        OutlinedTextField(
                            value = newPassenger,
                            onValueChange = {
                                newPassenger = it
                            },
                            modifier = Modifier.weight(1f),
                            placeholder = {
                                Text("Passenger name")
                            },
                            singleLine = true
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        IconButton(
                            onClick = {

                                if (newPassenger.isNotBlank()) {

                                    passengers.add(
                                        Passenger(
                                            newPassenger.trim(),
                                            routePoints.lastIndex
                                        )
                                    )

                                    newPassenger = ""
                                    showPassengerField = false
                                }
                            }
                        ) {

                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = "Add passenger"
                            )
                        }
                    }

                } else {

                    OutlinedButton(
                        onClick = {
                            showPassengerField = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {

                        Icon(
                            Icons.Default.PersonAdd,
                            contentDescription = null
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Text("Add passenger")
                    }
                }
            }

            item {

                Spacer(modifier = Modifier.height(20.dp))

                FareSplitPreview(
                    passengers = passengers,
                    routePoints = routePoints
                )
            }

            item {
                Spacer(modifier = Modifier.height(20.dp))
            }
        }

        Button(
            onClick = onContinue,
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
                .height(56.dp),
            shape = RoundedCornerShape(16.dp)
        ) {

            Text(
                "COMPARE POOL RIDES",
                fontWeight = FontWeight.Bold
            )
        }
    }
}


/* ============================================================
   ROUTE POINT
   ============================================================ */

@Composable
fun RoutePointCard(
    icon: String,
    label: String,
    place: String
) {

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        )
    ) {

        Row(
            modifier = Modifier.padding(15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Text(
                icon,
                fontSize = 24.sp
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column {

                Text(
                    label,
                    fontSize = 11.sp,
                    color = Color.Gray
                )

                Text(
                    place,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}


/* ============================================================
   PASSENGER CARD
   ============================================================ */

@Composable
fun PassengerCard(
    passenger: Passenger,
    routePoints: List<String>
) {

    var expanded by remember {
        mutableStateOf(false)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        )
    ) {

        Column(
            modifier = Modifier.padding(15.dp)
        ) {

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {

                Icon(
                    Icons.Default.Person,
                    contentDescription = null
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column(
                    modifier = Modifier.weight(1f)
                ) {

                    Text(
                        passenger.name,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "Drop: ${routePoints.getOrElse(passenger.dropIndex) {
                            routePoints.last()
                        }}",
                        color = Color.Gray,
                        fontSize = 13.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box {

                OutlinedButton(
                    onClick = {
                        expanded = true
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {

                    Text(
                        "Choose drop-off"
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Icon(
                        Icons.Default.ArrowDropDown,
                        contentDescription = null
                    )
                }

                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = {
                        expanded = false
                    }
                ) {

                    routePoints.forEachIndexed { index, point ->

                        if (index > 0) {

                            DropdownMenuItem(
                                text = {
                                    Text(point)
                                },
                                onClick = {

                                    passenger.dropIndex = index
                                    expanded = false
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}


/* ============================================================
   FARE SPLIT
   ============================================================ */

@Composable
fun FareSplitPreview(
    passengers: List<Passenger>,
    routePoints: List<String>
) {

    val totalFare = 450

    /*
     * Each route segment counts as one distance unit.
     *
     * Example:
     *
     * Pickup → Stop 1 → Stop 2 → Destination
     *
     * = 3 route segments.
     *
     * Passenger who gets off at Stop 1 travels 1 segment.
     * Passenger who travels to Destination travels 3 segments.
     */

    val passengerWeights = passengers.map { passenger ->

        passenger.dropIndex.coerceAtLeast(1)
    }

    val totalWeight =
        passengerWeights.sum().coerceAtLeast(1)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFFEFF2FF)
        )
    ) {

        Column(
            modifier = Modifier.padding(18.dp)
        ) {

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {

                Text(
                    "💰",
                    fontSize = 24.sp
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column {

                    Text(
                        "Estimated fare split",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )

                    Text(
                        "₹$totalFare total",
                        color = Color.Gray,
                        fontSize = 13.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(15.dp))

            passengers.forEachIndexed { index, passenger ->

                val weight = passengerWeights[index]

                val share =
                    (totalFare.toDouble() * weight / totalWeight)
                        .roundToInt()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Column(
                        modifier = Modifier.weight(1f)
                    ) {

                        Text(
                            passenger.name,
                            fontWeight = FontWeight.Medium
                        )

                        Text(
                            "Drop: ${
                                routePoints.getOrElse(
                                    passenger.dropIndex
                                ) {
                                    routePoints.last()
                                }
                            }",
                            color = Color.Gray,
                            fontSize = 12.sp
                        )
                    }

                    Text(
                        "₹$share",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                "Split is estimated according to each passenger's route distance. Final fares may vary.",
                fontSize = 11.sp,
                color = Color.Gray
            )
        }
    }
}


/* ============================================================
   COMPARISON
   ============================================================ */

@Composable
fun ComparisonScreen(
    rideType: String,
    isPool: Boolean,
    onRideSelected: (Ride) -> Unit
) {

    val rides = remember(rideType, isPool) {

        val regularRides = when (rideType) {

            "Bike" -> listOf(
                Ride("Rapido", "Bike", 82, 4, 17, true),
                Ride("Uber", "Moto", 96, 6, 18),
                Ride("Ola", "Bike", 104, 5, 19)
            )

            "Scooty" -> listOf(
                Ride("Rapido", "Scooty", 78, 4, 18, true),
                Ride("Uber", "Scooter", 92, 6, 19),
                Ride("Ola", "Scooty", 99, 5, 20)
            )

            "Auto" -> listOf(
                Ride("Rapido", "Auto", 128, 5, 21, true),
                Ride("Ola", "Auto", 135, 6, 22),
                Ride("Uber", "Auto", 142, 7, 23)
            )

            "Cab" -> listOf(
                Ride("Ola", "Mini", 185, 6, 24, true),
                Ride("Uber", "Go", 192, 7, 25),
                Ride("Rapido", "Cab", 198, 8, 25)
            )

            else -> listOf(
                Ride("Ola", "Prime SUV", 395, 8, 28, true),
                Ride("Rapido", "Cab XL", 410, 9, 29),
                Ride("Uber", "XL", 420, 9, 30)
            )
        }

        if (isPool) {

            regularRides.mapIndexed { index, ride ->

                val poolPrice =
                    (ride.price * 0.85).roundToInt()

                ride.copy(
                    price = poolPrice,
                    cheapest = index == 0
                )
            }

        } else {

            regularRides
        }
    }

    val cheapest =
        rides.minByOrNull { it.price }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF7F8FC))
    ) {

        Column(
            modifier = Modifier.padding(20.dp)
        ) {

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {

                Text(
                    if (isPool)
                        "$rideType • Pool"
                    else
                        "$rideType fares",
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                "GITAM University → Raidurg Metro",
                color = Color.Gray,
                fontSize = 14.sp
            )

            if (isPool) {

                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFE8F5E9)
                ) {

                    Text(
                        "👥 Shared ride • Estimated pool pricing",
                        modifier = Modifier.padding(
                            horizontal = 10.dp,
                            vertical = 7.dp
                        ),
                        color = Color(0xFF2E7D32),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                "CHEAPEST OPTION",
                color = Color.Gray,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )

            Row(
                verticalAlignment = Alignment.Bottom
            ) {

                Text(
                    "₹${cheapest?.price ?: 0}",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF20243A)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    "across ${rides.size} providers",
                    color = Color.Gray
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                bottom = 30.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {

            items(rides) { ride ->

                RideCard(
                    ride = ride,
                    onClick = {
                        onRideSelected(ride)
                    }
                )
            }
        }
    }
}


/* ============================================================
   RIDE CARD
   ============================================================ */

@Composable
fun RideCard(
    ride: Ride,
    onClick: () -> Unit
) {

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                onClick()
            },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp
        )
    ) {

        Column(
            modifier = Modifier.padding(20.dp)
        ) {

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {

                Text(
                    ride.provider,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.weight(1f))

                Text(
                    "₹${ride.price}",
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(5.dp))

            Text(
                ride.rideType,
                color = Color.Gray
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                "${ride.eta} min away • ${ride.duration} min trip",
                color = Color.Gray,
                fontSize = 14.sp
            )

            if (ride.cheapest) {

                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFE8F5E9)
                ) {

                    Text(
                        "🏆 CHEAPEST",
                        modifier = Modifier.padding(
                            horizontal = 10.dp,
                            vertical = 6.dp
                        ),
                        color = Color(0xFF2E7D32),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(15.dp))

            Button(
                onClick = onClick,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {

                Text("SELECT")
            }
        }
    }
}


/* ============================================================
   DETAILS
   ============================================================ */

@Composable
fun RideDetailsScreen(
    provider: String,
    price: String,
    rideType: String,
    onBack: () -> Unit
) {

    var booking by remember {
        mutableStateOf(false)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF7F8FC))
            .padding(20.dp)
    ) {

        IconButton(
            onClick = onBack
        ) {

            Icon(
                Icons.Default.ArrowBack,
                contentDescription = "Back"
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            provider,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            rideType,
            color = Color.Gray
        )

        Spacer(modifier = Modifier.height(30.dp))

        Text(
            "Estimated fare",
            color = Color.Gray
        )

        Text(
            "₹$price",
            fontSize = 42.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(30.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp)
        ) {

            Column(
                modifier = Modifier.padding(20.dp)
            ) {

                Text(
                    "Your trip",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )

                Spacer(modifier = Modifier.height(15.dp))

                Text("📍 GITAM University")

                Spacer(modifier = Modifier.height(10.dp))

                Text("↓")

                Spacer(modifier = Modifier.height(10.dp))

                Text("📍 Raidurg Metro Station")

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    "4 min away • approximately 17 min trip",
                    color = Color.Gray
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            "Final fare may vary depending on traffic, demand, waiting time and provider pricing.",
            color = Color.Gray,
            fontSize = 12.sp
        )

        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick = {
                booking = true
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(16.dp)
        ) {

            Text(
                if (booking)
                    "✓ RIDE SELECTED"
                else
                    "BOOK RIDE",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
