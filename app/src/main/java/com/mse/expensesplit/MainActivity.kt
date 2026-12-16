package com.mse.expensesplit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.mse.expensesplit.ui.screens.AddExpenseScreen
import com.mse.expensesplit.ui.screens.GroupScreen
import com.mse.expensesplit.ui.screens.HomeScreen
import com.mse.expensesplit.ui.theme.ExpenseSplitTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ExpenseSplitTheme {
                val navController = rememberNavController()
                NavHost(navController = navController, startDestination = "home") {
                    composable("home") {
                        HomeScreen(onGroupClick = { groupId ->
                            navController.navigate("group/$groupId")
                        })
                    }
                    composable("group/{groupId}") { backStackEntry ->
                        val groupId = backStackEntry.arguments?.getString("groupId") ?: ""
                        GroupScreen(
                            groupId = groupId,
                            onBack = { navController.popBackStack() },
                            onAddExpense = { navController.navigate("group/$groupId/add-expense") }
                        )
                    }
                    composable("group/{groupId}/add-expense") { backStackEntry ->
                        val groupId = backStackEntry.arguments?.getString("groupId") ?: ""
                        AddExpenseScreen(
                            groupId = groupId,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
