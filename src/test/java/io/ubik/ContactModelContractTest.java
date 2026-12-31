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
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.annotations.SerializedName;
import io.swagger.v3.oas.models.media.Schema;
import io.ubik.cdr.Operator;
import io.ubik.contact.Action;
import io.ubik.contact.ChangeNoticeResourceType;
import io.ubik.contact.ContactSortField;
import io.ubik.contact.ListContactRequest;
import io.ubik.contact.ListSeq;
import io.ubik.contact.UpdateContactRequest;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/**
 * Each organization contact model holds exactly the fields of its schema in the public contacts
 * OpenAPI file, each update field has its setter, and each enum exactly its values.
 */
class ContactModelContractTest {

  private static final Map<String, Schema> SCHEMAS =
      PublicOpenAPI.CONTACTS.model().getComponents().getSchemas();

  @Test
  void eachModelHasExactlyItsSchemaFields() {
    Map<Schema<?>, Class<?>> models = new LinkedHashMap<>();
    for (String name : new String[] {"Contact", "PhoneNumber", "ChangeNotice"}) {
      models.put(SCHEMAS.get(name), classOf(name));
    }
    // A search answers ListContactResponse here since before the lists had a seq.
    models.put(SCHEMAS.get("SearchContactResponse"), classOf("ListContactResponse"));
    models.put(SCHEMAS.get("ListContactResponse"), classOf("ListContactWithSeqResponse"));
    assertModels(models);
  }

  /** The file has a SEQ message's data in the message's text only. */
  @Test
  void theSeqMessageIsTheOneOnSeqReads() {
    Schema<?> data = (Schema<?>) SCHEMAS.get("SocketMessage").getProperties().get("data_base64");
    assertTrue(
        data.getDescription().contains("SEQ: {\"seq_list\":[{\"resource_type\":\"CONTACT\",\"org_id\":\""),
        data.getDescription());
    TreeSet<String> fields = new TreeSet<>();
    for (Field field : ListSeq.class.getDeclaredFields()) {
      SerializedName name = field.getAnnotation(SerializedName.class);
      if (name != null) {
        fields.add(name.value());
      }
    }
    assertEquals(new TreeSet<>(List.of("resource_type", "org_id", "seq")), fields);
  }

  @Test
  void eachUpdateFieldHasItsSetter() {
    Map<String, String> setters = new TreeMap<>();
    setters.put("fullname", "setFullname");
    setters.put("company_name", "setCompanyName");
    setters.put("phone_number_list", "setPhoneNumbers");
    assertEquals(new TreeSet<>(SCHEMAS.get("ContactUpdate").getProperties().keySet()), new TreeSet<>(setters.keySet()));
    TreeSet<String> declared = new TreeSet<>();
    for (Method method : UpdateContactRequest.Builder.class.getDeclaredMethods()) {
      if (Modifier.isPublic(method.getModifiers()) && method.getName().startsWith("set")) {
        declared.add(method.getName());
      }
    }
    assertEquals(new TreeSet<>(setters.values()), declared);
  }

  @Test
  void theAddFieldsAreTheFiles() {
    assertEquals(
        new TreeSet<>(List.of("org_id", "fullname", "company_name", "phone_number_list")),
        new TreeSet<>(SCHEMAS.get("AddContactRequest").getProperties().keySet()));
    Schema<?> numbers = SCHEMAS.get("PhoneNumberList");
    assertEquals(1, numbers.getMinItems().intValue());
    assertEquals(10, numbers.getMaxItems().intValue());
  }

  @Test
  void eachEnumHasExactlyItsSchemaValues() {
    assertEnum(Operator.class, enumOf("Operator", null));
    assertEnum(ChangeNoticeResourceType.class, enumOf("ChangeNotice", "resource_type"));
    assertEnum(Action.class, enumOf("ChangeNotice", "action"));
    List<String> sort = sortFields();
    assertTrue(sort.remove(""), "an empty sort field sorts by creation time");
    assertEnum(ContactSortField.class, sort);
  }

  private static List<String> sortFields() {
    Schema<?> sort = (Schema<?>) SCHEMAS.get("ContactListQuery").getProperties().get("sort");
    Schema<?> field = (Schema<?>) sort.getProperties().get("field_name");
    List<String> values = new ArrayList<>();
    for (Object value : field.getEnum()) {
      values.add(String.valueOf(value));
    }
    return values;
  }

  @Test
  void everyFilterFieldHasItsSetter() {
    List<String> fields = enumOf("ContactOperation", "field_name");
    TreeSet<String> setters = new TreeSet<>();
    for (Method method : ListContactRequest.Builder.class.getDeclaredMethods()) {
      String name = method.getName();
      if (Modifier.isPublic(method.getModifiers())
          && name.startsWith("set")
          && !name.equals("setSort")
          && !name.equals("setNbPerPage")
          && !name.equals("setPage")) {
        setters.add(name);
      }
    }
    assertEquals(setterNames(fields), setters);
  }

  @Test
  void thePageSizeLimitIsTheFiles() {
    Schema<?> nbPerPage = (Schema<?>) SCHEMAS.get("Limit").getProperties().get("nb_per_page");
    assertEquals(ListContactRequest.MAX_NB_PER_PAGE, nbPerPage.getMaximum().intValue());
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
      return Class.forName(simpleName.contains(".") ? "io.ubik." + simpleName : "io.ubik.contact." + simpleName);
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
