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
import io.ubik.cdr.Operator;
import io.ubik.org.Address;
import io.ubik.phone.ListPhoneRequest;
import io.ubik.phone.PhoneSortField;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/**
 * Each phone model holds exactly the fields of its schema in the public phone
 * OpenAPI file, the update value classes the fields of their update schemas,
 * and each enum exactly its values.
 */
class PhoneModelContractTest {

  private static final Map<String, Schema> SCHEMAS =
      PublicOpenAPI.PHONE.model().getComponents().getSchemas();

  @Test
  void eachModelHasExactlyItsSchemaFields() {
    Map<Schema<?>, Class<?>> models = new LinkedHashMap<>();
    String[] names = {
      "PublicGetPhoneResponse", "PublicListPhoneResponse", "AddPhoneResponse", "GetMohClassResponse",
      "OrderedFile", "AudioFile", "GetUserResponse", "GetUserResponseAuthUser", "PublicRegistration",
      "PingResult", "CallRecordingSettings", "AnnouncementSettings", "Owner", "OwnerAuthGroup"
    };
    for (String name : names) {
      models.put(SCHEMAS.get(name), classOf(name));
    }
    models.put(SCHEMAS.get("APICallerID"), classOf("ApiCallerId"));
    models.put(SCHEMAS.get("Address"), Address.class);
    // What the update sends for an address: the same fields.
    Schema<?> updateAddress = (Schema<?>) SCHEMAS.get("UpdateAddressValue").getProperties().get("value");
    models.put(updateAddress, Address.class);
    assertModels(models);
  }

  @Test
  void theUpdateHasASetterForEachSetting() {
    TreeSet<String> settings = new TreeSet<>(SCHEMAS.get("UpdatePhoneRequest").getProperties().keySet());
    assertEquals(true, settings.remove("org_id"));
    TreeSet<String> setters = new TreeSet<>();
    for (java.lang.reflect.Method method : io.ubik.phone.UpdatePhoneRequest.Builder.class.getDeclaredMethods()) {
      if (java.lang.reflect.Modifier.isPublic(method.getModifiers()) && method.getName().startsWith("set")) {
        setters.add(method.getName());
      }
    }
    // Named as the extension's.
    assertEquals(true, settings.remove("owner_email_list"));
    assertEquals(true, settings.remove("owner_auth_group_id_list"));
    TreeSet<String> expected = new TreeSet<>(setterNames(settings));
    expected.add("setOwnerEmails");
    expected.add("setOwnerAuthGroupIds");
    assertEquals(expected, setters);
  }

  @Test
  void eachEnumHasExactlyItsSchemaValues() {
    assertEnum(Operator.class, enumOf("Operator", null));
    List<String> sort = enumOf("PublicPhoneSort", "field_name");
    assertEquals(true, sort.remove(""), "an empty sort field sorts by description");
    assertEnum(PhoneSortField.class, sort);
  }

  @Test
  void everyFilterFieldHasItsSetter() {
    List<String> fields = enumOf("PublicPhoneOperation", "field_name");
    TreeSet<String> setters = new TreeSet<>();
    for (java.lang.reflect.Method method : ListPhoneRequest.Builder.class.getDeclaredMethods()) {
      String name = method.getName();
      if (java.lang.reflect.Modifier.isPublic(method.getModifiers())
          && name.startsWith("set")
          && !name.equals("setSort")
          && !name.equals("setNbPerPage")
          && !name.equals("setPage")) {
        setters.add(name);
      }
    }
    assertEquals(setterNames(fields), setters);
  }

  private static TreeSet<String> setterNames(Iterable<String> fields) {
    TreeSet<String> expected = new TreeSet<>();
    for (String field : fields) {
      StringBuilder setter = new StringBuilder("set");
      for (String part : field.split("_")) {
        setter.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
      }
      expected.add(setter.toString());
    }
    return expected;
  }

  private static void assertModels(Map<Schema<?>, Class<?>> models) {
    for (Map.Entry<Schema<?>, Class<?>> model : models.entrySet()) {
      Map<String, Schema> properties = model.getKey().getProperties();
      String where = model.getValue().getSimpleName();
      TreeSet<String> java = new TreeSet<>();
      for (Field field : model.getValue().getDeclaredFields()) {
        SerializedName name = field.getAnnotation(SerializedName.class);
        if (name == null) {
          continue;
        }
        java.add(name.value());
        Schema<?> property = properties.get(name.value());
        if (property != null && "int64".equals(property.getFormat())) {
          assertEquals(long.class, field.getType(), where + "." + name.value() + " is int64");
        }
      }
      assertEquals(new TreeSet<>(properties.keySet()), java, where);
    }
  }

  private static Class<?> classOf(String simpleName) {
    try {
      return Class.forName("io.ubik.phone." + simpleName);
    } catch (ClassNotFoundException e) {
      throw new AssertionError(e);
    }
  }

  private static List<String> enumOf(String schema, String property) {
    Schema<?> s = SCHEMAS.get(schema);
    if (property != null) {
      s = (Schema<?>) s.getProperties().get(property);
    }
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
