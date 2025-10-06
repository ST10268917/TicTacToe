package com.aj.TicTacToe2

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.GridLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class SoloActivity : AppCompatActivity() {
    private lateinit var gridLayout: GridLayout
    private lateinit var resetButton: Button
    private var gameState = Array(9) { "" }
    private var gameOver = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_solo)

        gridLayout = findViewById(R.id.gridLayout)
        resetButton = findViewById(R.id.resetButton)

        initializeBoard()

        resetButton.setOnClickListener {
            resetGame()
        }
    }

    private fun initializeBoard() {
        gridLayout.removeAllViews()
        for (i in 0 until 9) {
            val button = Button(this).apply {
                layoutParams = GridLayout.LayoutParams().apply {
                    width = 0
                    height = 0
                    rowSpec = GridLayout.spec(i / 3, 1f)
                    columnSpec = GridLayout.spec(i % 3, 1f)
                }
                text = ""
                textSize = 32f
                setOnClickListener {
                    playGame(this, i)
                }
            }
            gridLayout.addView(button)
        }
    }

    private fun playGame(button: Button, cellIndex: Int) {
        if (gameOver || gameState[cellIndex].isNotEmpty()) {
            return
        }

        // Player move
        gameState[cellIndex] = "X"
        button.text = "X"

        if (checkForWin()) return

        // AI move with slight delay for better UX
        gridLayout.postDelayed({
            if (!gameOver) {
                aiMove()
            }
        }, 300)
    }

    private fun aiMove() {
        val bestMove = findBestMove()

        if (bestMove != -1) {
            val button = gridLayout.getChildAt(bestMove) as Button
            gameState[bestMove] = "O"
            button.text = "O"
            checkForWin()
        }
    }

    private fun findBestMove(): Int {
        var bestScore = Int.MIN_VALUE
        var bestMove = -1

        for (i in gameState.indices) {
            if (gameState[i] == "") {
                gameState[i] = "O"
                val score = minimax(gameState, 0, false)
                gameState[i] = ""

                if (score > bestScore) {
                    bestScore = score
                    bestMove = i
                }
            }
        }

        return bestMove
    }

    private fun minimax(state: Array<String>, depth: Int, isMaximizing: Boolean): Int {
        // Check terminal states
        if (isWinner(state, "O")) return 10 - depth  // AI wins (prefer faster wins)
        if (isWinner(state, "X")) return depth - 10  // Player wins (prefer later losses)
        if (state.none { it.isEmpty() }) return 0     // Draw

        if (isMaximizing) {
            // AI's turn (O) - maximize score
            var maxScore = Int.MIN_VALUE
            for (i in state.indices) {
                if (state[i] == "") {
                    state[i] = "O"
                    val score = minimax(state, depth + 1, false)
                    state[i] = ""
                    maxScore = maxOf(maxScore, score)
                }
            }
            return maxScore
        } else {
            // Player's turn (X) - minimize score
            var minScore = Int.MAX_VALUE
            for (i in state.indices) {
                if (state[i] == "") {
                    state[i] = "X"
                    val score = minimax(state, depth + 1, true)
                    state[i] = ""
                    minScore = minOf(minScore, score)
                }
            }
            return minScore
        }
    }

    private fun isWinner(state: Array<String>, player: String): Boolean {
        val winningPositions = arrayOf(
            arrayOf(0, 1, 2), arrayOf(3, 4, 5), arrayOf(6, 7, 8),
            arrayOf(0, 3, 6), arrayOf(1, 4, 7), arrayOf(2, 5, 8),
            arrayOf(0, 4, 8), arrayOf(2, 4, 6)
        )
        return winningPositions.any { pos ->
            state[pos[0]] == player && state[pos[1]] == player && state[pos[2]] == player
        }
    }

    private fun checkForWin(): Boolean {
        val winningPositions = arrayOf(
            arrayOf(0, 1, 2), arrayOf(3, 4, 5), arrayOf(6, 7, 8),
            arrayOf(0, 3, 6), arrayOf(1, 4, 7), arrayOf(2, 5, 8),
            arrayOf(0, 4, 8), arrayOf(2, 4, 6)
        )

        for (pos in winningPositions) {
            if (gameState[pos[0]] == gameState[pos[1]] &&
                gameState[pos[1]] == gameState[pos[2]] &&
                gameState[pos[0]] != "") {

                val winner = gameState[pos[0]]
                showToast(if (winner == "X") "You win!" else "AI wins!")
                gameOver = true
                resetButton.visibility = View.VISIBLE
                return true
            }
        }

        if (gameState.none { it.isEmpty() }) {
            showToast("It's a draw!")
            gameOver = true
            resetButton.visibility = View.VISIBLE
            return true
        }

        return false
    }

    private fun resetGame() {
        gameState.fill("")
        gameOver = false
        resetButton.visibility = View.INVISIBLE
        initializeBoard()
        Toast.makeText(this, "Your turn (X)", Toast.LENGTH_SHORT).show()
    }

    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}