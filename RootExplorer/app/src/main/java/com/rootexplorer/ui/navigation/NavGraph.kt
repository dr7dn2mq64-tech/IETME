package com.rootexplorer.ui.navigation

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.rootexplorer.FileManagerViewModel
import com.rootexplorer.ui.screens.*
import com.rootexplorer.util.FileEntry
import java.net.URLDecoder
import java.net.URLEncoder

/**
 * 导航路由
 */
object Routes {
    const val FILE_LIST = "file_list"
    const val APK_DETAIL = "apk_detail/{path}"
    const val TEXT_EDITOR = "text_editor/{path}"
    const val SETTINGS = "settings"

    fun apkDetail(path: String) = "apk_detail/${URLEncoder.encode(path, "UTF-8")}"
    fun textEditor(path: String) = "text_editor/${URLEncoder.encode(path, "UTF-8")}"
}

/**
 * 主导航图
 */
@Composable
fun RootExplorerNavGraph(
    navController: NavHostController,
    viewModel: FileManagerViewModel = viewModel()
) {
    NavHost(
        navController = navController,
        startDestination = Routes.FILE_LIST,
        enterTransition = {
            slideInHorizontally(
                initialOffsetX = { it },
                animationSpec = tween(
                    durationMillis = 350,
                    easing = FastOutSlowInEasing
                )
            ) + fadeIn(animationSpec = tween(300))
        },
        exitTransition = {
            slideOutHorizontally(
                targetOffsetX = { -it / 3 },
                animationSpec = tween(
                    durationMillis = 300,
                    easing = FastOutSlowInEasing
                )
            ) + fadeOut(animationSpec = tween(200))
        },
        popEnterTransition = {
            slideInHorizontally(
                initialOffsetX = { -it / 3 },
                animationSpec = tween(
                    durationMillis = 350,
                    easing = FastOutSlowInEasing
                )
            ) + fadeIn(animationSpec = tween(300))
        },
        popExitTransition = {
            slideOutHorizontally(
                targetOffsetX = { it },
                animationSpec = tween(
                    durationMillis = 300,
                    easing = FastOutSlowInEasing
                )
            ) + fadeOut(animationSpec = tween(200))
        }
    ) {
        // 文件列表
        composable(Routes.FILE_LIST) {
            FileListScreen(
                viewModel = viewModel,
                onFileClick = { file ->
                    when {
                        file.isDirectory -> viewModel.enterDirectory(file.path)
                        file.isApk -> navController.navigate(Routes.apkDetail(file.path))
                        file.isText -> navController.navigate(Routes.textEditor(file.path))
                        file.isArchive -> {
                            // 对于压缩包，可以导航到特殊的查看器或直接解压
                            // 这里先记录路径，后续可以扩展
                        }
                        else -> {
                            // 其他文件类型 - 尝试用文本编辑器打开
                            navController.navigate(Routes.textEditor(file.path))
                        }
                    }
                },
                onNavigateToSettings = {
                    navController.navigate(Routes.SETTINGS)
                }
            )
        }

        // APK 详情
        composable(
            route = Routes.APK_DETAIL,
            arguments = listOf(navArgument("path") { type = NavType.StringType }),
            enterTransition = {
                slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = tween(350, easing = FastOutSlowInEasing)
                ) + fadeIn(animationSpec = tween(300))
            },
            exitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { -it / 3 },
                    animationSpec = tween(300, easing = FastOutSlowInEasing)
                ) + fadeOut(animationSpec = tween(200))
            },
            popEnterTransition = {
                slideInHorizontally(
                    initialOffsetX = { -it / 3 },
                    animationSpec = tween(350, easing = FastOutSlowInEasing)
                ) + fadeIn(animationSpec = tween(300))
            },
            popExitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec = tween(300, easing = FastOutSlowInEasing)
                ) + fadeOut(animationSpec = tween(200))
            }
        ) { backStackEntry ->
            val path = backStackEntry.arguments?.getString("path")?.let {
                URLDecoder.decode(it, "UTF-8")
            } ?: ""
            ApkDetailScreen(
                apkPath = path,
                onBack = { navController.popBackStack() }
            )
        }

        // 文本编辑器
        composable(
            route = Routes.TEXT_EDITOR,
            arguments = listOf(navArgument("path") { type = NavType.StringType }),
            enterTransition = {
                slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = tween(350, easing = FastOutSlowInEasing)
                ) + fadeIn(animationSpec = tween(300))
            }
        ) { backStackEntry ->
            val path = backStackEntry.arguments?.getString("path")?.let {
                URLDecoder.decode(it, "UTF-8")
            } ?: ""
            TextEditorScreen(
                filePath = path,
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }

        // 设置
        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = { navController.popBackStack() }
            )
        }
    }
}