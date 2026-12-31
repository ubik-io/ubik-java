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
import io.ubik.invoice.Change;
import io.ubik.invoice.CostPeriodKind;
import io.ubik.invoice.InvoiceLineKind;
import io.ubik.invoice.InvoiceSortField;
import io.ubik.invoice.InvoiceStatus;
import io.ubik.invoice.InvoiceTaxBasis;
import io.ubik.invoice.Language;
import io.ubik.invoice.ListInvoiceRequest;
import io.ubik.invoice.PeriodDayKind;
import io.ubik.invoice.SubjectType;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/**
 * Each invoice model holds exactly the fields of its schema in the public invoices OpenAPI file,
 * each filter field has its setter, and each enum exactly its values.
 */
class InvoiceModelContractTest {

  private static final Map<String, Schema> SCHEMAS =
      PublicOpenAPI.BILLING_INVOICES.model().getComponents().getSchemas();

  @Test
  void eachModelHasExactlyItsSchemaFields() {
    for (String name :
        new String[] {
          "CustomerListInvoiceResponse", "InvoiceSummary", "InvoiceResponse", "InvoiceBillingIdentityResponse",
          "CustomerLineItemResponse",
          "CustomerTaxResponse", "DocumentResponse", "DocumentDownload", "CurrentPeriod", "PeriodDay",
          "PeriodChange", "PeriodFax", "BillingSchedule", "CostHistoryResponse", "CostPeriod", "Rate",
          "RecurringRate", "PerUnitRate", "MeteredRate"
        }) {
      assertModel(SCHEMAS.get(name), classOf(name));
    }
  }

  @Test
  void eachEnumHasExactlyItsSchemaValues() {
    assertEnum(Language.class, enumOf(SCHEMAS.get("Language")));
    assertEnum(InvoiceStatus.class, enumOf(SCHEMAS.get("InvoiceStatus")));
    assertEnum(InvoiceLineKind.class, enumOf(SCHEMAS.get("InvoiceLineKind")));
    assertEnum(InvoiceTaxBasis.class, enumOf(SCHEMAS.get("InvoiceTaxBasis")));
    assertEnum(PeriodDayKind.class, enumOf(property(SCHEMAS.get("PeriodDay"), "kind")));
    assertEnum(SubjectType.class, enumOf(property(SCHEMAS.get("PeriodChange"), "subject_type")));
    assertEnum(Change.class, enumOf(property(SCHEMAS.get("PeriodChange"), "change")));
    assertEnum(CostPeriodKind.class, enumOf(property(SCHEMAS.get("CostPeriod"), "kind")));
    Schema<?> operationList = property(listQuery(), "filter", "operation_list");
    assertEnum(Operator.class, enumOf(property(operationList.getItems(), "operator")));
  }

  @Test
  void theFourInlineEnumsAreTheOnlyOnes() {
    int inline = 0;
    for (Map.Entry<String, Schema> schema : SCHEMAS.entrySet()) {
      Map<String, Schema> properties = schema.getValue().getProperties();
      if (properties == null || schema.getKey().equals("CustomerListInvoiceRequest")) {
        continue;
      }
      for (Schema<?> property : properties.values()) {
        if (property.getEnum() != null) {
          inline++;
        }
      }
    }
    assertEquals(4, inline, "every inline enum of a model has its Java enum above");
  }

  @Test
  void theSortFieldsAreTheFilesButTheEmptyOne() {
    List<String> wire = enumOf(property(listQuery(), "sort", "field_name"));
    wire.remove("");
    assertEnum(InvoiceSortField.class, wire);
  }

  @Test
  void everyFilterFieldHasItsSetter() {
    Schema<?> operationList = property(listQuery(), "filter", "operation_list");
    List<String> fields = enumOf(property(operationList.getItems(), "field_name"));
    TreeSet<String> expected = new TreeSet<>();
    for (String field : fields) {
      StringBuilder setter = new StringBuilder("set");
      for (String part : field.split("_")) {
        setter.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
      }
      expected.add(setter.toString());
    }
    TreeSet<String> setters = new TreeSet<>();
    for (Method method : ListInvoiceRequest.Builder.class.getDeclaredMethods()) {
      String name = method.getName();
      if (Modifier.isPublic(method.getModifiers())
          && name.startsWith("set")
          && !name.equals("setSort")
          && !name.equals("setNbPerPage")
          && !name.equals("setPage")) {
        setters.add(name);
      }
    }
    assertEquals(expected, setters);
  }

  @Test
  void thePageSizeLimitIsTheFiles() {
    Schema<?> nbPerPage = property(listQuery(), "limit", "nb_per_page");
    assertEquals(ListInvoiceRequest.MAX_NB_PER_PAGE, nbPerPage.getMaximum().intValue());
  }

  private static Schema<?> listQuery() {
    return (Schema<?>) SCHEMAS.get("CustomerListInvoiceRequest").getProperties().get("list_query");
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
      return Class.forName("io.ubik.invoice." + simpleName);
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
