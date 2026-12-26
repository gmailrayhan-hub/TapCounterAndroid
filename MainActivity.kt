package com.example.tapcounter

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import java.math.BigInteger

class MainActivity : Activity() {
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val db by lazy { FirebaseFirestore.getInstance() }
    private val limit = BigInteger("1000000000000")
    private lateinit var root: LinearLayout
    private lateinit var numberView: TextView
    private var count = BigInteger.ZERO
    private var busy = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility =
            (View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_STABLE)
        if (auth.currentUser == null) showLogin() else loadCounter()
    }

    private fun baseScreen() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(android.graphics.Color.BLACK)
            setOnClickListener { increment() }
            isClickable = true
        }
        setContentView(root)
    }

    private fun showLogin() {
        baseScreen()
        val title = TextView(this).apply {
            text = "TAP COUNTER"
            textSize = 25f
            setTextColor(android.graphics.Color.WHITE)
            gravity = Gravity.CENTER
        }
        val subtitle = TextView(this).apply {
            text = "Sign in to keep your number safe"
            textSize = 14f
            setTextColor(0xFFAAAAAA.toInt())
            gravity = Gravity.CENTER
        }
        val button = Button(this).apply {
            text = "Continue with Google"
            setOnClickListener { startGoogleSignIn() }
        }
        root.addView(title)
        root.addView(subtitle)
        root.addView(button)
    }

    private fun startGoogleSignIn() {
        // Replace this resource value through Firebase setup (google-services.json).
        val clientId = getString(R.string.default_web_client_id)
        val options = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(clientId).requestEmail().build()
        val client = GoogleSignIn.getClient(this, options)
        @Suppress("DEPRECATION")
        startActivityForResult(client.signInIntent, 7001)
    }

    @Deprecated("Legacy Google Sign-In activity result")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: android.content.Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 7001 && resultCode == RESULT_OK) {
            val task = GoogleSignIn.getSignedInAccountFromIntent(data)
            try {
                val credential = GoogleAuthProvider.getCredential(task.getResult(com.google.android.gms.common.api.ApiException::class.java).idToken, null)
                auth.signInWithCredential(credential).addOnSuccessListener { loadCounter() }
                    .addOnFailureListener { showError(it.message ?: "Google login failed") }
            } catch (e: Exception) { showError(e.message ?: "Google login failed") }
        }
    }

    private fun loadCounter() {
        val uid = auth.currentUser?.uid ?: return showLogin()
        db.collection("counters").document(uid).get()
            .addOnSuccessListener { doc ->
                val saved = doc.getString("value") ?: "0"
                count = try { BigInteger(saved).coerceAtMost(limit) } catch (_: Exception) { BigInteger.ZERO }
                showCounter()
            }
            .addOnFailureListener { showError(it.message ?: "Could not load saved number") }
    }

    private fun showCounter() {
        baseScreen()
        numberView = TextView(this).apply {
            text = count.toString()
            textSize = 180f
            setTextColor(android.graphics.Color.WHITE)
            gravity = Gravity.CENTER
            includeFontPadding = false
        }
        root.addView(numberView, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT
        ))
        val hint = TextView(this).apply {
            text = "Tap anywhere to count"
            textSize = 11f
            setTextColor(0xFF555555.toInt())
            gravity = Gravity.CENTER
        }
        root.addView(hint)
    }

    private fun increment() {
        val uid = auth.currentUser?.uid ?: return
        if (busy || count >= limit) return
        busy = true
        val ref = db.collection("counters").document(uid)
        db.runTransaction { tx ->
            val snap = tx.get(ref)
            val old = try { BigInteger(snap.getString("value") ?: "0") } catch (_: Exception) { BigInteger.ZERO }
            val next = old.add(BigInteger.ONE).min(limit)
            tx.set(ref, mapOf("value" to next.toString(), "updatedAt" to FieldValue.serverTimestamp()), SetOptions.merge())
            next
        }.addOnSuccessListener { next ->
            count = next
            numberView.text = count.toString()
            busy = false
        }.addOnFailureListener {
            busy = false
            showError("Save failed. Check your internet and tap again.")
        }
    }

    private fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}
