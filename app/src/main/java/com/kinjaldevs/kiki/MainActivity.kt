package com.kinjaldevs.kiki

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val KikiBackground = Color(0xFF111116)
private val KikiSurface = Color(0xFF1B1B23)
private val KikiViolet = Color(0xFFB7A0FF)
private val KikiMuted = Color(0xFF9995A5)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { KikiApp() }
    }
}

@Composable
private fun KikiApp() {
    var selectedTab by remember { mutableIntStateOf(0) }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = KikiViolet,
            onPrimary = Color(0xFF21163D),
            background = KikiBackground,
            surface = KikiSurface,
            onBackground = Color(0xFFF5F2FA),
            onSurface = Color(0xFFF5F2FA),
            secondary = KikiMuted
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = KikiBackground
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                when (selectedTab) {
                    0 -> HomeScreen()
                    1 -> PlaceholderScreen("Albums", "Your collections will appear here.")
                    2 -> PlaceholderScreen("Favorites", "Your favorite moments will live here.")
                    else -> PlaceholderScreen("Private", "Your protected media space.")
                }

                NavigationBar(containerColor = KikiSurface) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Outlined.Collections, contentDescription = "Photos") },
                        label = { Text("Photos") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Outlined.FolderOpen, contentDescription = "Albums") },
                        label = { Text("Albums") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Outlined.FavoriteBorder, contentDescription = "Favorites") },
                        label = { Text("Favorites") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        icon = { Icon(Icons.Outlined.Lock, contentDescription = "Private") },
                        label = { Text("Private") }
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(22.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "kiki",
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-1.5).sp
                )
                Text(
                    text = "Your moments, together.",
                    color = KikiMuted,
                    fontSize = 13.sp
                )
            }
            Surface(
                shape = CircleShape,
                color = KikiSurface,
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Outlined.Search,
                        contentDescription = "Search",
                        tint = KikiViolet
                    )
                }
            }
        }

        Spacer(Modifier.height(28.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterPill("All", selected = true)
            FilterPill("Photos")
            FilterPill("Videos")
        }

        Spacer(Modifier.height(28.dp))
        Text(
            text = "YOUR LIBRARY",
            color = KikiMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.5.sp
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "A little space for\neverything you keep.",
            fontSize = 27.sp,
            lineHeight = 33.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Your photos and videos will appear here once media access is enabled.",
            color = KikiMuted,
            fontSize = 14.sp,
            lineHeight = 20.sp
        )
        Spacer(Modifier.height(24.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(9) { index ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp)
                        .background(
                            color = if (index % 2 == 0) KikiSurface else Color(0xFF24212F),
                            shape = RoundedCornerShape(15.dp)
                        )
                )
            }
        }
    }
}

@Composable
private fun FilterPill(label: String, selected: Boolean = false) {
    Surface(
        color = if (selected) KikiViolet else KikiSurface,
        shape = RoundedCornerShape(50)
    ) {
        Text(
            text = label,
            color = if (selected) Color(0xFF21163D) else Color(0xFFE8E4EF),
            modifier = Modifier.padding(horizontal = 17.dp, vertical = 10.dp),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun PlaceholderScreen(title: String, subtitle: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text(subtitle, color = KikiMuted)
    }
}
