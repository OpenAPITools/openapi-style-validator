package org.openapitools.openapistylevalidator;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import org.eclipse.microprofile.openapi.models.media.Schema;

final class DataTypeFormatValidator {
    // Formats listed in the OpenAPI 3.0.3 Data Types table.
    private static final Set<String> STANDARD_FORMATS = new HashSet<>(
            Arrays.asList("int32", "int64", "float", "double", "byte", "binary", "date", "date-time", "password"));

    private final ValidatorParameters parameters;
    private final ErrorAggregator errors;

    DataTypeFormatValidator(ValidatorParameters parameters, ErrorAggregator errors) {
        this.parameters = parameters;
        this.errors = errors;
    }

    void validate(String model, Schema schema) {
        validate(model, "", schema, Collections.newSetFromMap(new IdentityHashMap<>()));
    }

    private void validate(String model, String path, Schema schema, Set<Schema> ancestors) {
        // Named references are checked at their definition. A shared inline schema can occur at several paths.
        if (schema == null || schema.getRef() != null || !ancestors.add(schema)) {
            return;
        }
        String format = schema.getFormat();
        if (format != null) {
            if (parameters.getForbiddenDataTypeFormats().contains(format)) {
                errors.logInvalidDataTypeFormat(model, path, "Forbidden data type format '" + format + "'");
            } else if (!STANDARD_FORMATS.contains(format)
                    && !parameters.getCustomDataTypeFormats().contains(format)) {
                errors.logInvalidDataTypeFormat(model, path, "Unknown data type format '" + format + "'");
            }
        }

        String prefix = path.isEmpty() ? "" : path + ".";
        if (schema.getProperties() != null) {
            schema.getProperties().forEach((name, property) -> validate(model, prefix + name, property, ancestors));
        }
        validate(model, path + "[]", schema.getItems(), ancestors);
        validate(model, prefix + "additionalProperties", schema.getAdditionalPropertiesSchema(), ancestors);
        validate(model, prefix + "not", schema.getNot(), ancestors);
        validateAlternatives(model, prefix + "allOf", schema.getAllOf(), ancestors);
        validateAlternatives(model, prefix + "anyOf", schema.getAnyOf(), ancestors);
        validateAlternatives(model, prefix + "oneOf", schema.getOneOf(), ancestors);
        ancestors.remove(schema);
    }

    private void validateAlternatives(String model, String path, List<Schema> schemas, Set<Schema> ancestors) {
        if (schemas != null) {
            for (int i = 0; i < schemas.size(); i++) {
                validate(model, path + "[" + i + "]", schemas.get(i), ancestors);
            }
        }
    }
}
