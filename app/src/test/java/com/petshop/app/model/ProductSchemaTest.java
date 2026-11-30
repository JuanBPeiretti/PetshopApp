/** Revisado y firmado por: Juan Peiretti (Backend y API) */
package com.petshop.app.model;

import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.media.Schema;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** El OpenAPI tiene que admitir nulos en los campos que la API acepta vacíos (Schemathesis los encontró en la marca). */
class ProductSchemaTest {

    @Test
    @SuppressWarnings("rawtypes")
    void optionalFieldsAreDeclaredNullableAndRequiredOnesAreNot() {
        Map<String, Schema> schemas = ModelConverters.getInstance().read(Product.class);
        Map<?, ?> properties = schemas.get("Product").getProperties();

        for (String optional : new String[] {"brand", "oldPrice", "imageUrl", "badge", "precioPromocional", "tipoPromocion"}) {
            assertThat(((Schema) properties.get(optional)).getNullable()).as(optional).isTrue();
        }
        for (String required : new String[] {"name", "price", "categoryId", "stock"}) {
            assertThat(((Schema) properties.get(required)).getNullable()).as(required).isNotEqualTo(true);
        }
    }
}
