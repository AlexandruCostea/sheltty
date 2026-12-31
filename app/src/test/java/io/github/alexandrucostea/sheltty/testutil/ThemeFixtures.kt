package io.github.alexandrucostea.sheltty.testutil

import java.io.File

fun bundledTheme(name: String): String = File("../themes/$name.toml").readText()
