/*
 * Copyright 2026 UBIK inc.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.ubik;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.annotations.SerializedName;
import io.swagger.v3.oas.models.media.Schema;
import io.ubik.billingcontact.Contact;
import io.ubik.billingcontact.ContactResponse;
import io.ubik.billingcontact.Language;
import io.ubik.billingcontact.Source;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/**
 * Each billing contacts model holds exactly the fields of its schema in the public billing contacts
 * OpenAPI file, and each enum exactly its values.
 */
class BillingContactModelContractTest {

  private static final Map<String, Schema> SCHEMAS =
      PublicOpenAPI.BILLING_CONTACTS.model().getComponents().getSchemas();

  @Test
  void eachModelHasExactlyItsSchemaFields() {
    assertModel(SCHEMAS.get("ContactResponse"), ContactResponse.class);
    assertModel(SCHEMAS.get("Contact"), Contact.class);
  }

  @Test
  void theRequestSendsOnlyTheList() {
    assertEquals(
        new TreeSet<>(List.of("contact_list")),
        new TreeSet<>(SCHEMAS.get("PutContactRequest").getProperties().keySet()));
  }

  @Test
  void eachEnumHasExactlyItsSchemaValues() {
    assertEnum(Language.class, enumOf(SCHEMAS.get("Language")));
    assertEnum(Source.class, enumOf(SCHEMAS.get("Source")));
  }

  private static void assertModel(Schema<?> schema, Class<?> type) {
    Map<String, Schema> properties = schema.getProperties();
    TreeSet<String> java = new TreeSet<>();
    for (Field field : type.getDeclaredFields()) {
      SerializedName name = field.getAnnotation(SerializedName.class);
      if (name == null) {
        continue;
      }
      java.add(name.value());
      Schema<?> property = properties.get(name.value());
      if (property != null && "int64".equals(property.getFormat())) {
        assertEquals(long.class, field.getType(), type.getSimpleName() + "." + name.value() + " is int64");
      }
    }
    assertEquals(new TreeSet<>(properties.keySet()), java, type.getSimpleName());
  }

  private static List<String> enumOf(Schema<?> s) {
    List<String> values = new ArrayList<>();
    for (Object value : s.getEnum()) {
      values.add(String.valueOf(value));
    }
    return values;
  }

  private static <E extends Enum<E>> void assertEnum(Class<E> type, List<String> wire) {
    List<String> java = new ArrayList<>();
    for (E constant : type.getEnumConstants()) {
      if (!constant.name().equals("UNRECOGNIZED")) {
        try {
          java.add((String) type.getMethod("getValue").invoke(constant));
        } catch (ReflectiveOperationException e) {
          throw new AssertionError(e);
        }
      }
    }
    assertEquals(new TreeSet<>(wire), new TreeSet<>(java), type.getSimpleName());
  }
}
