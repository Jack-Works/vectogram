package com.vectogram.client

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.vectogram.core.design.LocalRenderBridgeUserSuffix
import com.vectogram.core.design.VectogramTheme
import com.vectogram.core.model.AppLanguage
import com.vectogram.core.model.AuthSessionState
import com.vectogram.feature.auth.AuthViewModel
import com.vectogram.feature.auth.CrossVerificationOverlay
import com.vectogram.feature.auth.InitialSyncScreen
import com.vectogram.feature.auth.KeyRecoveryScreen
import com.vectogram.feature.auth.LoginScreen
import com.vectogram.feature.auth.SecurityCenterScreen
import com.vectogram.feature.chat.ChatScreen
import com.vectogram.feature.chat.RoomProfileScreen
import com.vectogram.feature.chat.UserProfileScreen
import com.vectogram.feature.chats.ChatListScreen
import com.vectogram.feature.chats.ChatsViewModel
import com.vectogram.feature.chats.NewChatScreen
import com.vectogram.feature.chats.NewGroupScreen
import com.vectogram.feature.chats.SettingsScreen
import com.vectogram.feature.chats.StickerPacksManageScreen

private object VectogramRoutes {
    const val CHATS = "chats"
    const val CHAT = "chat/{roomId}"
    const val ROOM_PROFILE = "room_profile/{roomId}"
    const val USER_PROFILE = "user_profile/{userId}"
    const val NEW_CHAT = "new_chat"
    const val NEW_GROUP = "new_group"
    const val SETTINGS = "settings"
    const val SECURITY = "security"
    const val KEY_RECOVERY = "key_recovery"
    const val STICKERS = "stickers"

    fun chat(roomId: String): String = "chat/${Uri.encode(roomId)}"
    fun roomProfile(roomId: String): String = "room_profile/${Uri.encode(roomId)}"
    fun userProfile(userId: String): String = "user_profile/${Uri.encode(userId)}"
}

@Composable
fun VectogramApp(
    container: AppContainer,
    onApplyLanguage: (AppLanguage) -> Unit,
) {
    val preferences by container.preferencesRepository.preferences.collectAsStateWithLifecycle()
    val authState by container.matrixRepository.authState.collectAsStateWithLifecycle()
    var allowSyncInBackground by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        container.matrixRepository.restoreSession()
    }

    LaunchedEffect(authState) {
        when (authState) {
            is AuthSessionState.LoggedOut -> allowSyncInBackground = false
            is AuthSessionState.Ready -> {
                allowSyncInBackground = false
                container.stickerRepository.syncFromMatrixAccountData()
            }
            else -> Unit
        }
    }

    VectogramTheme(themeMode = preferences.themeMode) {
        CompositionLocalProvider(
            LocalRenderBridgeUserSuffix provides preferences.renderBridgeUserSuffix,
        ) {
            val authViewModel: AuthViewModel = viewModel(
                factory = AuthViewModel.factory(
                    matrixRepository = container.matrixRepository,
                    preferencesRepository = container.preferencesRepository,
                ),
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(VectogramTheme.colors.windowBackground),
            ) {
                when (val state = authState) {
                    is AuthSessionState.Loading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = VectogramTheme.colors.primaryAccent)
                        }
                    }

                    is AuthSessionState.LoggedOut -> {
                        LoginScreen(
                            viewModel = authViewModel,
                            onLanguageSelected = onApplyLanguage,
                        )
                    }

                    is AuthSessionState.SyncingInitial -> {
                        if (!allowSyncInBackground) {
                            InitialSyncScreen(
                                syncState = state,
                                onSkipToBackground = { allowSyncInBackground = true },
                            )
                        } else {
                            AuthenticatedNavHost(
                                container = container,
                                authViewModel = authViewModel,
                                onApplyLanguage = onApplyLanguage,
                            )
                        }
                    }

                    is AuthSessionState.Ready -> {
                        AuthenticatedNavHost(
                            container = container,
                            authViewModel = authViewModel,
                            onApplyLanguage = onApplyLanguage,
                        )
                    }
                }

                // Global SAS cross-verification overlay accessible from any authenticated screen
                if (authState is AuthSessionState.Ready || authState is AuthSessionState.SyncingInitial) {
                    CrossVerificationOverlay(viewModel = authViewModel)
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedNavHost(
    container: AppContainer,
    authViewModel: AuthViewModel,
    onApplyLanguage: (AppLanguage) -> Unit,
) {
    val navController = rememberNavController()
    val chatsViewModel: ChatsViewModel = viewModel(
        factory = ChatsViewModel.factory(
            matrixRepository = container.matrixRepository,
            preferencesRepository = container.preferencesRepository,
            stickerRepository = container.stickerRepository,
        ),
    )

    NavHost(
        navController = navController,
        startDestination = VectogramRoutes.CHATS,
    ) {
        composable(VectogramRoutes.CHATS) {
            ChatListScreen(
                viewModel = chatsViewModel,
                onOpenRoom = { roomId -> navController.navigate(VectogramRoutes.chat(roomId)) },
                onOpenNewChat = { navController.navigate(VectogramRoutes.NEW_CHAT) },
                onOpenNewGroup = { navController.navigate(VectogramRoutes.NEW_GROUP) },
                onOpenSettings = { navController.navigate(VectogramRoutes.SETTINGS) },
                onOpenSecurity = { navController.navigate(VectogramRoutes.SECURITY) },
                onOpenStickers = { navController.navigate(VectogramRoutes.STICKERS) },
                onLoggedOut = { /* authState automatically transitions to LoggedOut */ },
            )
        }

        composable(
            route = VectogramRoutes.CHAT,
            arguments = listOf(navArgument("roomId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val encodedRoomId = backStackEntry.arguments?.getString("roomId").orEmpty()
            val roomId = Uri.decode(encodedRoomId)
            ChatScreen(
                roomId = roomId,
                matrixRepository = container.matrixRepository,
                stickerRepository = container.stickerRepository,
                preferencesRepository = container.preferencesRepository,
                onNavigateBack = { navController.popBackStack() },
                onOpenSecuritySettings = { navController.navigate(VectogramRoutes.SECURITY) },
                onOpenRoomProfile = { targetRoomId ->
                    navController.navigate(VectogramRoutes.roomProfile(targetRoomId))
                },
                onOpenUserProfile = { targetUserId ->
                    navController.navigate(VectogramRoutes.userProfile(targetUserId))
                },
            )
        }

        composable(
            route = VectogramRoutes.ROOM_PROFILE,
            arguments = listOf(navArgument("roomId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val roomId = Uri.decode(backStackEntry.arguments?.getString("roomId").orEmpty())
            RoomProfileScreen(
                roomId = roomId,
                matrixRepository = container.matrixRepository,
                onNavigateBack = { navController.popBackStack() },
                onOpenMemberProfile = { userId ->
                    navController.navigate(VectogramRoutes.userProfile(userId))
                },
                onLeftRoom = {
                    navController.popBackStack(VectogramRoutes.CHATS, inclusive = false)
                },
            )
        }

        composable(
            route = VectogramRoutes.USER_PROFILE,
            arguments = listOf(navArgument("userId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val userId = Uri.decode(backStackEntry.arguments?.getString("userId").orEmpty())
            UserProfileScreen(
                userId = userId,
                matrixRepository = container.matrixRepository,
                onNavigateBack = { navController.popBackStack() },
                onOpenDirectRoom = { dmRoomId ->
                    navController.navigate(VectogramRoutes.chat(dmRoomId)) {
                        popUpTo(VectogramRoutes.CHATS)
                    }
                },
            )
        }

        composable(VectogramRoutes.NEW_CHAT) {
            NewChatScreen(
                viewModel = chatsViewModel,
                onBack = { navController.popBackStack() },
                onOpenRoom = { roomId ->
                    navController.navigate(VectogramRoutes.chat(roomId)) {
                        popUpTo(VectogramRoutes.CHATS)
                    }
                },
                onOpenNewGroup = { navController.navigate(VectogramRoutes.NEW_GROUP) },
            )
        }

        composable(VectogramRoutes.NEW_GROUP) {
            NewGroupScreen(
                viewModel = chatsViewModel,
                onBack = { navController.popBackStack() },
                onGroupCreated = { roomId ->
                    navController.navigate(VectogramRoutes.chat(roomId)) {
                        popUpTo(VectogramRoutes.CHATS)
                    }
                },
            )
        }

        composable(VectogramRoutes.SETTINGS) {
            SettingsScreen(
                viewModel = chatsViewModel,
                onBack = { navController.popBackStack() },
                onLanguageSelected = onApplyLanguage,
                onOpenSecurity = { navController.navigate(VectogramRoutes.SECURITY) },
                onOpenStickers = { navController.navigate(VectogramRoutes.STICKERS) },
            )
        }

        composable(VectogramRoutes.SECURITY) {
            SecurityCenterScreen(
                viewModel = authViewModel,
                onNavigateBack = { navController.popBackStack() },
                onOpenKeyRecovery = { navController.navigate(VectogramRoutes.KEY_RECOVERY) },
                showVerificationOverlay = false,
            )
        }

        composable(VectogramRoutes.KEY_RECOVERY) {
            KeyRecoveryScreen(
                viewModel = authViewModel,
                onNavigateBack = { navController.popBackStack() },
            )
        }

        composable(VectogramRoutes.STICKERS) {
            StickerPacksManageScreen(
                viewModel = chatsViewModel,
                onBack = { navController.popBackStack() },
            )
        }
    }
}
