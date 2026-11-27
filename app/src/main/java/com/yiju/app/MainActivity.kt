package com.yiju.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.remember
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.yiju.app.data.HouseRepository
import com.yiju.app.ui.screens.HomeScreen
import com.yiju.app.ui.screens.HouseDetailScreen
import com.yiju.app.ui.screens.HouseEditScreen
import com.yiju.app.ui.theme.YiJuTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        setContent {
            YiJuTheme {
                val repository = remember { HouseRepository.getInstance(applicationContext) }
                val navController = rememberNavController()

                NavHost(
                    navController = navController,
                    startDestination = "home"
                ) {
                    composable("home") {
                        HomeScreen(
                            repository = repository,
                            onAddHouseClick = { navController.navigate("edit/0") },
                            onHouseClick = { houseId -> navController.navigate("detail/$houseId") }
                        )
                    }

                    composable(
                        route = "edit/{houseId}",
                        arguments = listOf(navArgument("houseId") { type = NavType.LongType })
                    ) { backStackEntry ->
                        val houseId = backStackEntry.arguments?.getLong("houseId") ?: 0L
                        HouseEditScreen(
                            houseId = houseId,
                            repository = repository,
                            onSaved = { savedId ->
                                if (houseId == 0L) {
                                    // 新建保存后直接跳到该房源详情页查看汇总（返回即回首页）
                                    navController.navigate("detail/$savedId") {
                                        popUpTo("home") { inclusive = false }
                                    }
                                } else {
                                    navController.popBackStack()
                                }
                            },
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }

                    composable(
                        route = "detail/{houseId}",
                        arguments = listOf(navArgument("houseId") { type = NavType.LongType })
                    ) { backStackEntry ->
                        val houseId = backStackEntry.arguments?.getLong("houseId") ?: 0L
                        HouseDetailScreen(
                            houseId = houseId,
                            repository = repository,
                            onEditClick = { id -> navController.navigate("edit/$id") },
                            onSwitchHouse = { nextId ->
                                navController.navigate("detail/$nextId") {
                                    popUpTo("home") { inclusive = false }
                                }
                            },
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
