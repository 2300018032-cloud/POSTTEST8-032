package com.kiy_032.posttest7_032

data class Task(
    var id: Long = 0,
    var title: String = "",
    var description: String? = null,
    var deadline: String = "",
    var isDone: Boolean = false
)