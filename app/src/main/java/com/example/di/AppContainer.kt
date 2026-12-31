package com.example.di

import android.content.Context
import com.example.R
import com.example.data.PreferencesRepository
import com.example.data.RaktBondhuRepository
import com.google.firebase.firestore.FirebaseFirestore

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    // CRITICAL: Always initialize Firestore with R.string.firestore_database_id (NEVER parameterless getInstance())
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(
        appContext.getString(R.string.firestore_database_id)
    )
    val preferences: PreferencesRepository = PreferencesRepository(appContext)
    val repository: RaktBondhuRepository = RaktBondhuRepository(firestore, preferences)
}
