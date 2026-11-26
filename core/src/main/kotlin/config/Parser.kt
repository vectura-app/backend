package com.github.vectura.backend.core.config

import tools.jackson.databind.ObjectMapper
import tools.jackson.dataformat.yaml.YAMLMapper
import tools.jackson.module.kotlin.KotlinModule

class ConfigParser {
    private val mapper: ObjectMapper = YAMLMapper.builder()
        .addModule(KotlinModule.Builder().build())
        .build()

    fun parse(yaml: String): Config =
        mapper.readValue(yaml, Config::class.java)
}