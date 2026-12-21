package com.sennagiapp.mgaide.data.network

import com.sennagiapp.mgaide.data.local.AppJson
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {
    private const val BASE_URL = "https://cdn.lightxi.com/cloudreve/uploads/"

    val apiService: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(AppHttp.client)
            .addConverterFactory(GsonConverterFactory.create(AppJson.gson))
            .build()
            .create(ApiService::class.java)
    }
}
