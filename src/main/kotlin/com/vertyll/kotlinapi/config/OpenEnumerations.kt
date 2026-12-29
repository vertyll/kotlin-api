package com.vertyll.kotlinapi.config

import io.swagger.v3.core.converter.AnnotatedType
import io.swagger.v3.core.converter.ModelConverter
import io.swagger.v3.core.converter.ModelConverterContext
import io.swagger.v3.oas.models.media.Schema
import tools.jackson.databind.type.TypeFactory
import kotlin.reflect.KClass

/**
 * Lists the values of an enumeration that may grow as `examples`, and says so in the words of the Zalando guidelines:
 * `enum` would promise a client that the list is closed.
 */
class OpenEnumerations(
    vararg open: KClass<out Enum<*>>,
) : ModelConverter {
    private val open: Set<Class<*>> = open.mapTo(mutableSetOf()) { it.java }

    override fun resolve(
        type: AnnotatedType,
        context: ModelConverterContext,
        chain: Iterator<ModelConverter>,
    ): Schema<*>? {
        val schema = if (chain.hasNext()) chain.next().resolve(type, context, chain) else null
        if (schema?.enum != null && TypeFactory.createDefaultInstance().constructType(type.type).rawClass in open) {
            openUp(schema)
        }
        return schema
    }

    private fun <T : Any> openUp(schema: Schema<T>) {
        schema.examples = schema.enum
        schema.enum = null
        schema.description = listOfNotNull(MAY_GROW, schema.description).joinToString(" ")
    }

    private companion object {
        const val MAY_GROW = "Extensible enum."
    }
}
