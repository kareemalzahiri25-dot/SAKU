package com.saku.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.saku.app.ui.assets.AddAssetScreen
import com.saku.app.ui.auth.ForgotPasswordScreen
import com.saku.app.ui.auth.LoginScreen
import com.saku.app.ui.auth.OtpVerificationScreen
import com.saku.app.ui.auth.RegisterScreen
import com.saku.app.ui.main.MainScreen
import com.saku.app.ui.pockets.CreatePocketScreen
import com.saku.app.ui.pockets.PocketsAndAssetsScreen
import com.saku.app.ui.profile.AssetIconsScreen
import com.saku.app.ui.profile.BalanceSourcesScreen
import com.saku.app.ui.profile.BudgetCategoriesScreen
import com.saku.app.ui.profile.EditProfileScreen
import com.saku.app.ui.profile.GeminiApiScreen
import com.saku.app.ui.profile.ProfileScreen
import com.saku.app.ui.reports.ReportsScreen
import com.saku.app.ui.transaction.AddTransactionScreen
import com.saku.app.ui.transaction.TransactionDetailScreen
import com.saku.app.ui.transaction.TransactionHistoryScreen

@Composable
fun MainNavigation(initialRoute: NavKey = Main) {
    val backStack = rememberNavBackStack(initialRoute)
    var pendingProfileUpdatedNotice by remember { mutableStateOf(false) }
    var pendingBalanceSourcesUpdatedNotice by remember { mutableStateOf(false) }

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryProvider =
            entryProvider {
                // 1. Beranda / Dashboard (Frame 133)
                entry<Main> {
                    MainScreen(onItemClick = { navKey -> backStack.add(navKey) })
                }

                // 2. Page Kantong Saya (Frame 380)
                entry<PocketsAndAssets> { key ->
                    PocketsAndAssetsScreen(
                        initialTab = key.initialTab,
                        onNavigateToCreatePocket = {
                            backStack.add(CreatePocket)
                        },
                        onNavigateToAdd = { backStack.add(AddTransaction(initialTab = 0)) },
                        onNavigateToHome = {
                            backStack.clear()
                            backStack.add(Main)
                        },
                        onNavigateToReports = {
                            backStack.clear()
                            backStack.add(Reports(initialTab = 0))
                        },
                        onNavigateToProfile = {
                            backStack.clear()
                            backStack.add(Profile)
                        }
                    )
                }

                // 3. Page Buat Kantong (Frame 1823)
                entry<CreatePocket> {
                    CreatePocketScreen(
                        onNavigateBack = { backStack.removeLastOrNull() },
                        onNavigateToAddAsset = { backStack.add(AddAsset) },
                        onNavigateToBudgetCategories = { backStack.add(BudgetCategories) }
                    )
                }

                // 4. Page Tambah Aset (Frame 1888)
                entry<AddAsset> {
                    AddAssetScreen(
                        onNavigateBack = { backStack.removeLastOrNull() }
                    )
                }

                // 5. Page Tambah - Scan Struk & Input Manual (Frames 729 & 808)
                entry<AddTransaction> { key ->
                    AddTransactionScreen(
                        initialTab = key.initialTab,
                        onNavigateBack = {
                            if (backStack.size > 1) {
                                backStack.removeLastOrNull()
                            } else {
                                backStack.clear()
                                backStack.add(Main)
                            }
                        },
                        onNavigateToHome = {
                            backStack.clear()
                            backStack.add(Main)
                        },
                        onNavigateToPockets = {
                            backStack.clear()
                            backStack.add(PocketsAndAssets(initialTab = 0))
                        },
                        onNavigateToReports = {
                            backStack.clear()
                            backStack.add(Reports(initialTab = 0))
                        },
                        onNavigateToProfile = {
                            backStack.clear()
                            backStack.add(Profile)
                        },
                        onNavigateToEditApi = {
                            backStack.add(GeminiApiConfig)
                        }
                    )
                }

                // 6. Page Laporan (Statistik Bulanan & Aset Saya)
                entry<Reports> { key ->
                    ReportsScreen(
                        initialTab = key.initialTab,
                        onNavigateToHome = {
                            backStack.clear()
                            backStack.add(Main)
                        },
                        onNavigateToPockets = {
                            backStack.clear()
                            backStack.add(PocketsAndAssets(initialTab = 0))
                        },
                        onNavigateToProfile = {
                            backStack.clear()
                            backStack.add(Profile)
                        },
                        onNavigateToAdd = { backStack.add(AddTransaction(initialTab = 0)) },
                        onNavigateToAddAsset = {
                            if (backStack.lastOrNull() is Reports) {
                                backStack[backStack.lastIndex] = Reports(initialTab = 1)
                            }
                            backStack.add(AddAsset)
                        },
                        onTransactionClick = { detail ->
                            backStack.add(detail)
                        }
                    )
                }

                // 6b. Page Riwayat Transaksi Lengkap (dari Lihat Semua di Beranda)
                entry<TransactionHistory> {
                    TransactionHistoryScreen(
                        onNavigateBack = {
                            if (backStack.lastOrNull() == TransactionHistory) {
                                backStack.removeLastOrNull()
                            }
                        },
                        onTransactionClick = { detail ->
                            backStack.add(detail)
                        }
                    )
                }

                // 7. Page Detail Transaksi (Frame 2008)
                entry<TransactionDetail> { key ->
                    TransactionDetailScreen(
                        detail = key,
                        onNavigateBack = { backStack.removeLastOrNull() }
                    )
                }

                // 8. Page Profil & Pengaturan (Frame 1311)
                entry<Profile> {
                    ProfileScreen(
                        onNavigateToHome = {
                            backStack.clear()
                            backStack.add(Main)
                        },
                        onNavigateToPockets = {
                            backStack.clear()
                            backStack.add(PocketsAndAssets(initialTab = 0))
                        },
                        onNavigateToReports = {
                            backStack.clear()
                            backStack.add(Reports(initialTab = 0))
                        },
                        onNavigateToEditProfile = { backStack.add(EditProfile) },
                        onNavigateToGeminiApi = { backStack.add(GeminiApiConfig) },
                        onNavigateToBalanceSources = { backStack.add(BalanceSources) },
                        onNavigateToAssetIcons = { backStack.add(AssetIcons) },
                        onNavigateToBudgetCategories = { backStack.add(BudgetCategories) },
                        onNavigateToAdd = { backStack.add(AddTransaction(initialTab = 0)) },
                        onLogout = {
                            backStack.clear()
                            backStack.add(Login)
                        },
                        showProfileUpdatedNotice = pendingProfileUpdatedNotice,
                        onProfileUpdatedNoticeShown = { pendingProfileUpdatedNotice = false },
                        showBalanceSourcesUpdatedNotice = pendingBalanceSourcesUpdatedNotice,
                        onBalanceSourcesUpdatedNoticeShown = { pendingBalanceSourcesUpdatedNotice = false }
                    )
                }

                // 9. Page Edit Profil (Foto, Nama, Email)
                entry<EditProfile> {
                    EditProfileScreen(
                        onNavigateBack = {
                            if (backStack.lastOrNull() == EditProfile) {
                                backStack.removeLastOrNull()
                            }
                        },
                        onSaveSuccess = {
                            pendingProfileUpdatedNotice = true
                            if (backStack.lastOrNull() == EditProfile) {
                                backStack.removeLastOrNull()
                            }
                            if (backStack.lastOrNull() != Profile) {
                                backStack.clear()
                                backStack.add(Profile)
                            }
                        }
                    )
                }

                // 9b. Page Khusus Konfigurasi API Gemini
                entry<GeminiApiConfig> {
                    GeminiApiScreen(
                        onNavigateBack = { backStack.removeLastOrNull() }
                    )
                }

                // 9c. Page Khusus Sumber Saldo
                entry<BalanceSources> {
                    BalanceSourcesScreen(
                        onNavigateBack = {
                            if (backStack.lastOrNull() == BalanceSources) {
                                backStack.removeLastOrNull()
                            }
                        },
                        onSaveSuccess = {
                            pendingBalanceSourcesUpdatedNotice = true
                            if (backStack.lastOrNull() == BalanceSources) {
                                backStack.removeLastOrNull()
                            }
                            if (backStack.lastOrNull() != Profile) {
                                backStack.clear()
                                backStack.add(Profile)
                            }
                        }
                    )
                }

                // 9d. Page Koleksi Ikon & Logo Aset
                entry<AssetIcons> {
                    AssetIconsScreen(
                        onNavigateBack = {
                            if (backStack.lastOrNull() == AssetIcons) {
                                backStack.removeLastOrNull()
                            }
                        }
                    )
                }

                // 9e. Page Kategori Anggaran
                entry<BudgetCategories> {
                    BudgetCategoriesScreen(
                        onNavigateBack = {
                            if (backStack.lastOrNull() == BudgetCategories) {
                                backStack.removeLastOrNull()
                            }
                        }
                    )
                }

                // 10. Page Login (Frame 1525)
                entry<Login> {
                    LoginScreen(
                        onLoginSuccess = {
                            backStack.clear()
                            backStack.add(Main)
                        },
                        onNavigateToRegister = { backStack.add(Register) },
                        onNavigateToForgotPassword = { backStack.add(ForgotPassword) }
                    )
                }

                // 11. Page Daftar Akun (Frame 1707)
                entry<Register> {
                    RegisterScreen(
                        onRegisterSuccess = {
                            backStack.clear()
                            backStack.add(Main)
                        },
                        onNavigateToLogin = {
                            backStack.clear()
                            backStack.add(Login)
                        },
                        onNavigateBack = { backStack.removeLastOrNull() }
                    )
                }

                // 12. Page Lupa Sandi (Frame 1706)
                entry<ForgotPassword> {
                    ForgotPasswordScreen(
                        onNavigateToOtp = { backStack.add(OtpVerification) },
                        onNavigateToLogin = {
                            backStack.clear()
                            backStack.add(Login)
                        },
                        onNavigateBack = { backStack.removeLastOrNull() }
                    )
                }

                // 13. Page Verifikasi OTP (Frame 2156)
                entry<OtpVerification> {
                    OtpVerificationScreen(
                        onResetSuccess = {
                            backStack.clear()
                            backStack.add(Main)
                        },
                        onNavigateToLogin = {
                            backStack.clear()
                            backStack.add(Login)
                        },
                        onNavigateBack = { backStack.removeLastOrNull() }
                    )
                }
            },
    )
}
