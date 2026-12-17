package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.i18n.AppStrings
import com.example.ui.GameViewModel
import com.example.ui.screens.GameplayScreen
import com.example.ui.screens.HowToPlayScreen
import com.example.ui.screens.LevelSelectScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShopScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.SkyDashTheme

object SkyDashRoutes {
    const val ROUTE_SPLASH = "splash"
    const val ROUTE_MENU = "menu"
    const val ROUTE_LEVEL_SELECT = "level_select"
    const val ROUTE_SHOP = "shop"
    const val ROUTE_SETTINGS = "settings"
    const val ROUTE_HOW_TO_PLAY = "how_to_play"
    const val ROUTE_GAME = "game/{level}"

    fun gameRoute(level: Int): String = "game/$level"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Immersive sticky landscape bar behavior on phones/tablets
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.statusBars())

        setContent {
            SkyDashTheme {
                val gameViewModel: GameViewModel = viewModel()
                val uiState by gameViewModel.uiState.collectAsStateWithLifecycle()
                val strings = AppStrings.forLanguage(uiState.settings.languageCode)
                val navController = rememberNavController()

                NavHost(
                    navController = navController,
                    startDestination = SkyDashRoutes.ROUTE_SPLASH,
                    modifier = Modifier
                ) {
                    composable(SkyDashRoutes.ROUTE_SPLASH) {
                        SplashScreen(
                            onFinished = {
                                navController.navigate(SkyDashRoutes.ROUTE_MENU) {
                                    popUpTo(SkyDashRoutes.ROUTE_SPLASH) { inclusive = true }
                                }
                            }
                        )
                    }

                    composable(SkyDashRoutes.ROUTE_MENU) {
                        MainMenuScreen(
                            uiState = uiState,
                            strings = strings,
                            onContinue = { level ->
                                gameViewModel.onButtonClick()
                                navController.navigate(SkyDashRoutes.gameRoute(level))
                            },
                            onPlayLevel1 = {
                                gameViewModel.onButtonClick()
                                gameViewModel.selectLevel(1)
                                navController.navigate(SkyDashRoutes.gameRoute(1))
                            },
                            onOpenLevelSelect = {
                                gameViewModel.onButtonClick()
                                navController.navigate(SkyDashRoutes.ROUTE_LEVEL_SELECT)
                            },
                            onOpenShop = {
                                gameViewModel.onButtonClick()
                                navController.navigate(SkyDashRoutes.ROUTE_SHOP)
                            },
                            onOpenSettings = {
                                gameViewModel.onButtonClick()
                                navController.navigate(SkyDashRoutes.ROUTE_SETTINGS)
                            },
                            onOpenHowToPlay = {
                                gameViewModel.onButtonClick()
                                navController.navigate(SkyDashRoutes.ROUTE_HOW_TO_PLAY)
                            }
                        )
                    }

                    composable(SkyDashRoutes.ROUTE_LEVEL_SELECT) {
                        LevelSelectScreen(
                            uiState = uiState,
                            strings = strings,
                            onSelectLevel = { level ->
                                gameViewModel.onButtonClick()
                                gameViewModel.selectLevel(level)
                                navController.navigate(SkyDashRoutes.gameRoute(level))
                            },
                            onBack = {
                                gameViewModel.onButtonClick()
                                navController.popBackStack()
                            }
                        )
                    }

                    composable(SkyDashRoutes.ROUTE_SHOP) {
                        ShopScreen(
                            uiState = uiState,
                            strings = strings,
                            onBuyOrEquip = { skin, cb ->
                                gameViewModel.onButtonClick()
                                gameViewModel.buyOrEquipSkin(skin, cb)
                            },
                            onBack = {
                                gameViewModel.onButtonClick()
                                navController.popBackStack()
                            }
                        )
                    }

                    composable(SkyDashRoutes.ROUTE_SETTINGS) {
                        SettingsScreen(
                            uiState = uiState,
                            strings = strings,
                            onToggleSound = { gameViewModel.setSoundEnabled(it) },
                            onToggleMusic = { gameViewModel.setMusicEnabled(it) },
                            onToggleVibration = { gameViewModel.setVibrationEnabled(it) },
                            onToggleTouchButtons = { gameViewModel.setOnScreenControls(it) },
                            onSelectLanguage = { gameViewModel.setLanguageCode(it) },
                            onResetProgress = { gameViewModel.resetAllProgress() },
                            onBack = {
                                gameViewModel.onButtonClick()
                                navController.popBackStack()
                            }
                        )
                    }

                    composable(SkyDashRoutes.ROUTE_HOW_TO_PLAY) {
                        HowToPlayScreen(
                            strings = strings,
                            onBack = {
                                gameViewModel.onButtonClick()
                                navController.popBackStack()
                            }
                        )
                    }

                    composable(
                        route = SkyDashRoutes.ROUTE_GAME,
                        arguments = listOf(navArgument("level") { type = NavType.IntType })
                    ) { backStackEntry ->
                        val levelArg = backStackEntry.arguments?.getInt("level") ?: 1
                        GameplayScreen(
                            initialLevelNumber = levelArg,
                            uiState = uiState,
                            strings = strings,
                            soundEngine = gameViewModel.soundEngine,
                            adManager = gameViewModel.adManager,
                            onRecordLevelWin = { lvl, score, coins, stars ->
                                gameViewModel.recordLevelWin(lvl, score, coins, stars)
                            },
                            onBankAbandonedRun = { coins, score ->
                                gameViewModel.bankAbandonedRun(coins, score)
                            },
                            onToggleOnScreenControls = { gameViewModel.setOnScreenControls(it) },
                            onExitToMenu = {
                                navController.popBackStack(SkyDashRoutes.ROUTE_MENU, inclusive = false)
                            }
                        )
                    }
                }
            }
        }
    }
}
