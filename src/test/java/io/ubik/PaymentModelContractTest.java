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
import io.ubik.payment.Language;
import io.ubik.payment.ListPaymentMethodRequest;
import io.ubik.payment.ListReceiptRequest;
import io.ubik.payment.PaymentMethodSortField;
import io.ubik.payment.PaymentMethodType;
import io.ubik.payment.ReceiptSortField;
import io.ubik.payment.ReceiptStatus;
import io.ubik.payment.TriggerKind;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/**
 * Each payment model holds exactly the fields of its schema in the public payments OpenAPI file,
 * each filter field has its setter, and each enum exactly its values.
 */
class PaymentModelContractTest {

  private static final Map<String, Schema> SCHEMAS =
      PublicOpenAPI.BILLING_PAYMENTS.model().getComponents().getSchemas();

  @Test
  void eachModelHasExactlyItsSchemaFields() {
    for (String name :
        new String[] {
          "PaymentState", "DeclinedCharge", "ProcessingCharge", "ListReceiptResponse", "ListedReceipt",
          "ListPaymentMethodResponse", "PaymentMethodResponse", "CreditCardInfo", "DocumentDownload"
        }) {
      assertModel(SCHEMAS.get(name), classOf(name));
    }
  }

  @Test
  void eachEnumHasExactlyItsSchemaValues() {
    assertEnum(TriggerKind.class, enumOf(SCHEMAS.get("TriggerKind")));
    assertEnum(Language.class, enumOf(SCHEMAS.get("Language")));
    assertEnum(ReceiptStatus.class, enumOf(SCHEMAS.get("ReceiptStatus")));
    assertEnum(PaymentMethodType.class, enumOf(property(SCHEMAS.get("PaymentMethodResponse"), "type")));
    Schema<?> methodConditions = property(listQuery("ListPaymentMethodRequest"), "filter", "operation_list");
    assertEnum(Operator.class, enumOf(property(methodConditions.getItems(), "operator")));
    assertEquals(List.of("="), enumOf(SCHEMAS.get("Operator")), "receipts compare with = only");
  }

  @Test
  void theSortFieldsAreTheFiles() {
    assertEnum(ReceiptSortField.class, enumOf(property(listQuery("ListReceiptRequest"), "sort", "field_name")));
    List<String> wire = enumOf(property(listQuery("ListPaymentMethodRequest"), "sort", "field_name"));
    wire.remove("");
    assertEnum(PaymentMethodSortField.class, wire);
  }

  @Test
  void everyFilterFieldHasItsSetter() {
    assertSetters("ListReceiptRequest", ListReceiptRequest.Builder.class);
    assertSetters("ListPaymentMethodRequest", ListPaymentMethodRequest.Builder.class);
  }

  @Test
  void theLimitsAreTheFiles() {
    assertEquals(
        ListReceiptRequest.MAX_NB_PER_PAGE,
        property(listQuery("ListReceiptRequest"), "limit", "nb_per_page").getMaximum().intValue());
    assertEquals(
        ListPaymentMethodRequest.MAX_NB_PER_PAGE,
        property(listQuery("ListPaymentMethodRequest"), "limit", "nb_per_page").getMaximum().intValue());
    Schema<?> receiptConditions = property(listQuery("ListReceiptRequest"), "filter", "operation_list");
    assertEquals(
        ListReceiptRequest.MAX_IDS, property(receiptConditions.getItems(), "values").getMaxItems().intValue());
  }

  private static void assertSetters(String schema, Class<?> builder) {
    Schema<?> operationList = property(listQuery(schema), "filter", "operation_list");
    TreeSet<String> expected = new TreeSet<>();
    for (String field : enumOf(property(operationList.getItems(), "field_name"))) {
      StringBuilder setter = new StringBuilder("set");
      for (String part : field.split("_")) {
        setter.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
      }
      expected.add(setter.toString());
    }
    TreeSet<String> setters = new TreeSet<>();
    for (Method method : builder.getDeclaredMethods()) {
      String name = method.getName();
      if (Modifier.isPublic(method.getModifiers())
          && name.startsWith("set")
          && !name.equals("setSort")
          && !name.equals("setNbPerPage")
          && !name.equals("setPage")) {
        setters.add(name);
      }
    }
    assertEquals(expected, setters, schema);
  }

  private static Schema<?> listQuery(String schema) {
    return (Schema<?>) SCHEMAS.get(schema).getProperties().get("list_query");
  }

  private static Schema<?> property(Schema<?> schema, String... names) {
    Schema<?> s = schema;
    for (String name : names) {
      s = (Schema<?>) s.getProperties().get(name);
    }
    return s;
  }

  private static void assertModel(Schema<?> schema, Class<?> type) {
    Map<String, Schema> properties = schema.getProperties();
    String where = type.getSimpleName();
    TreeSet<String> java = new TreeSet<>();
    for (Field field : type.getDeclaredFields()) {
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

  private static Class<?> classOf(String simpleName) {
    try {
      return Class.forName("io.ubik.payment." + simpleName);
    } catch (ClassNotFoundException e) {
      throw new AssertionError(e);
    }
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
