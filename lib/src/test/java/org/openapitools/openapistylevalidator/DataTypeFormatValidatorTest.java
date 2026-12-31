package org.openapitools.openapistylevalidator;

import static org.eclipse.microprofile.openapi.OASFactory.createSchema;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.eclipse.microprofile.openapi.OASFactory;
import org.eclipse.microprofile.openapi.models.OpenAPI;
import org.eclipse.microprofile.openapi.models.media.Schema;
import org.junit.jupiter.api.Test;
import org.openapitools.openapistylevalidator.styleerror.ModelStyleError;
import org.openapitools.openapistylevalidator.styleerror.StyleError;

class DataTypeFormatValidatorTest {
    private final ValidatorParameters options = TestDataProvider.createParametersDisablingAllValidations();

    private List<StyleError> validate(Schema model) {
        OpenAPI api = OASFactory.createOpenAPI()
                .info(OASFactory.createInfo())
                .components(OASFactory.createComponents().addSchema("User", model));
        return new OpenApiSpecStyleValidator(api).validate(options);
    }

    @Test
    void disabledByDefaultEvenWithForbiddenFormats() {
        options.setForbiddenDataTypeFormats(Collections.singletonList("date"));
        assertTrue(validate(createSchema()
                        .format("date")
                        .addProperty("id", createSchema().format("custom")))
                .isEmpty());
    }

    @Test
    void acceptsOpenApiFormatsAndMissingFormat() {
        options.setValidateDataTypeFormat(true);
        Schema model = createSchema();
        for (String format :
                Arrays.asList("int32", "int64", "float", "double", "byte", "binary", "date", "date-time", "password")) {
            model.addProperty(format, createSchema().format(format));
        }
        assertTrue(validate(model).isEmpty());
    }

    @Test
    void forbiddenTakesPrecedenceOverCustomAndStandardFormats() {
        options.setValidateDataTypeFormat(true)
                .setCustomDataTypeFormats(Arrays.asList("my-date-time", "legacy"))
                .setForbiddenDataTypeFormats(Arrays.asList("date-time", "legacy"));
        Schema model = createSchema()
                .addProperty("birth", createSchema().format("my-date-time"))
                .addProperty("start", createSchema().format("date-time"))
                .addProperty("end", createSchema().format("legacy"));
        List<StyleError> errors = validate(model);
        assertEquals(2, errors.size());
        assertTrue(errors.contains(
                new ModelStyleError("format", "Forbidden data type format 'date-time'", "User", "start")));
        assertTrue(
                errors.contains(new ModelStyleError("format", "Forbidden data type format 'legacy'", "User", "end")));
    }

    @Test
    void reportsCaseSensitiveUnknownFormatOnceAtReferencedComponent() {
        options.setValidateDataTypeFormat(true);
        Schema model = createSchema()
                .format("Date")
                .addProperty("parent", createSchema().ref("#/components/schemas/User"));
        List<StyleError> errors = validate(model);
        assertEquals(1, errors.size());
        assertEquals(
                "*ERROR* Section: Models: 'format' in model 'User' -> Unknown data type format 'Date'",
                errors.get(0).toString());
    }

    @Test
    void reportsNestedFormatsAtEachUseOfSharedInlineSchema() {
        options.setValidateDataTypeFormat(true);
        Schema value = createSchema().format("bad");
        Schema model = createSchema()
                .addProperty("records", createSchema().items(createSchema().addProperty("id", value)))
                .addProperty("lookup", createSchema().additionalPropertiesSchema(value))
                .allOf(Collections.singletonList(createSchema().oneOf(Collections.singletonList(value))))
                .anyOf(Collections.singletonList(createSchema().not(value)));
        List<StyleError> errors = validate(model);
        assertEquals(4, errors.size());
        for (String path :
                Arrays.asList("records[].id", "lookup.additionalProperties", "allOf[0].oneOf[0]", "anyOf[0].not")) {
            assertTrue(
                    errors.contains(new ModelStyleError("format", "Unknown data type format 'bad'", "User", path)),
                    path);
        }
    }

    @Test
    void stopsAtCyclesInProgrammaticallyConstructedSchemas() {
        options.setValidateDataTypeFormat(true);
        Schema model = createSchema().format("custom");
        model.items(model);
        assertEquals(1, validate(model).size());
    }
}
