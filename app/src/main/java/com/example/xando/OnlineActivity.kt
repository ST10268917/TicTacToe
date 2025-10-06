package com.aj.TicTacToe2

import android.content.ContentValues.TAG
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.GridLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.database.*

class OnlineActivity : AppCompatActivity() {
    private lateinit var dbRef: DatabaseReference
    private lateinit var gridLayout: GridLayout
    private lateinit var resetButton: Button
    private lateinit var statusText: TextView

    private var gameId: String? = null
    private var playerSymbol: String? = null
    private var isPlayerTurn = false
    private var gameState = Array(9) { "" }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_online)

        gridLayout = findViewById(R.id.gridLayout)
        resetButton = findViewById(R.id.resetButton)
        statusText = findViewById(R.id.statusText) // Add this to your XML

        dbRef = FirebaseDatabase.getInstance().reference

        showGameRoomDialog()

        resetButton.setOnClickListener {
            resetGame()
        }
        dbRef = FirebaseDatabase.getInstance().reference
        Log.d(TAG, "Firebase initialized")

        // Test connection
        testFirebaseConnection()

    }
    private fun testFirebaseConnection() {
        dbRef.child("test").setValue("connected")
            .addOnSuccessListener {
                Log.d(TAG, "✅ Firebase write successful")
                Toast.makeText(this, "Firebase Connected!", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "❌ Firebase write failed: ${e.message}")
                Toast.makeText(this, "Firebase Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }


    private fun showGameRoomDialog() {
        val options = arrayOf("Create Game", "Join Game")
        AlertDialog.Builder(this)
            .setTitle("Online Multiplayer")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> createGame()
                    1 -> joinGame()
                }
            }
            .setCancelable(false)
            .show()
    }

    private fun createGame() {
        gameId = dbRef.child("games").push().key
        playerSymbol = "X"

        val gameData = mapOf(
            "board" to List(9) { "" },
            "turn" to "X",
            "player1" to "Waiting...",
            "player2" to "",
            "status" to "waiting"
        )

        gameId?.let {
            dbRef.child("games").child(it).setValue(gameData)
            Toast.makeText(this, "Game created! ID: $gameId", Toast.LENGTH_LONG).show()
            statusText.text = "Waiting for opponent...\nGame ID: $gameId"
            initializeBoard()
            listenToBoard()
        }
    }

    private fun joinGame() {
        val input = android.widget.EditText(this)
        AlertDialog.Builder(this)
            .setTitle("Enter Game ID")
            .setView(input)
            .setPositiveButton("Join") { _, _ ->
                gameId = input.text.toString().trim()
                playerSymbol = "O"

                gameId?.let { id ->
                    dbRef.child("games").child(id).get().addOnSuccessListener { snapshot ->
                        if (snapshot.exists()) {
                            dbRef.child("games").child(id).child("player2").setValue("Player 2")
                            dbRef.child("games").child(id).child("status").setValue("playing")
                            Toast.makeText(this, "Joined game!", Toast.LENGTH_SHORT).show()
                            statusText.text = "Game started!"
                            initializeBoard()
                            listenToBoard()
                        } else {
                            Toast.makeText(this, "Game not found", Toast.LENGTH_SHORT).show()
                            finish()
                        }
                    }
                }
            }
            .setNegativeButton("Cancel") { _, _ -> finish() }
            .setCancelable(false)
            .show()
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
                    if (isPlayerTurn && text == "" && gameState[i] == "") {
                        makeMove(i)
                    }
                }
            }
            gridLayout.addView(button)
        }
    }

    private fun makeMove(index: Int) {
        gameState[index] = playerSymbol ?: return

        gameId?.let { id ->
            dbRef.child("games").child(id).child("board").setValue(gameState.toList())
            val nextTurn = if (playerSymbol == "X") "O" else "X"
            dbRef.child("games").child(id).child("turn").setValue(nextTurn)
        }
    }

    private fun listenToBoard() {
        gameId?.let { id ->
            dbRef.child("games").child(id).addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val board = snapshot.child("board").children.mapNotNull { it.getValue(String::class.java) }
                    val turn = snapshot.child("turn").getValue(String::class.java)
                    val status = snapshot.child("status").getValue(String::class.java)

                    if (board.size == 9) {
                        for (i in board.indices) {
                            gameState[i] = board[i]
                            val button = gridLayout.getChildAt(i) as Button
                            button.text = gameState[i]
                        }
                    }

                    isPlayerTurn = (turn == playerSymbol)

                    when {
                        status == "waiting" -> statusText.text = "Waiting for opponent..."
                        isPlayerTurn -> statusText.text = "Your turn ($playerSymbol)"
                        else -> statusText.text = "Opponent's turn"
                    }

                    checkForWin()
                }

                override fun onCancelled(error: DatabaseError) {
                    Toast.makeText(this@OnlineActivity, "Connection error", Toast.LENGTH_SHORT).show()
                }
            })
        }
    }

    private fun checkForWin() {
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
                statusText.text = if (winner == playerSymbol) "You win!" else "You lose!"
                Toast.makeText(this, "$winner wins!", Toast.LENGTH_LONG).show()
                resetButton.visibility = View.VISIBLE
                return
            }
        }

        if (gameState.none { it.isEmpty() }) {
            statusText.text = "Draw!"
            Toast.makeText(this, "It's a draw!", Toast.LENGTH_LONG).show()
            resetButton.visibility = View.VISIBLE
        }
    }

    private fun resetGame() {
        gameState.fill("")
        gameId?.let { id ->
            dbRef.child("games").child(id).child("board").setValue(gameState.toList())
            dbRef.child("games").child(id).child("turn").setValue("X")
        }
        resetButton.visibility = View.INVISIBLE
        initializeBoard()
    }
}