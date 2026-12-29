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
import io.ubik.phonenumber.DestinationType;
import io.ubik.phonenumber.FaxNotification;
import io.ubik.phonenumber.FaxNotificationEmail;
import io.ubik.phonenumber.FaxSettings;
import io.ubik.phonenumber.FixedHoliday;
import io.ubik.phonenumber.GeneralSettings;
import io.ubik.phonenumber.GetPhoneNumberResponse;
import io.ubik.phonenumber.HolidayType;
import io.ubik.phonenumber.IncomingCallsExtension;
import io.ubik.phonenumber.IncomingCallsIvr;
import io.ubik.phonenumber.IncomingCallsPhoneNumber;
import io.ubik.phonenumber.ListPhoneNumberRequest;
import io.ubik.phonenumber.PhoneNumberSortField;
import io.ubik.phonenumber.PhoneNumberStatus;
import io.ubik.phonenumber.PhoneNumberType;
import io.ubik.phonenumber.PublicHoliday;
import io.ubik.phonenumber.PublicHolidays;
import io.ubik.phonenumber.PublicIncomingCalls;
import io.ubik.phonenumber.PublicListPhoneNumberResponse;
import io.ubik.phonenumber.Schedule;
import io.ubik.phonenumber.Suggestion;
import io.ubik.phonenumber.TimeInterval;
import io.ubik.phonenumber.ValidateEmergencyAddressResponse;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/**
 * Each phone number model holds exactly the fields of its schema in the
 * public phone number OpenAPI file, and each enum exactly its values.
 */
class PhoneNumberModelContractTest {

  private static final Map<String, Schema> SCHEMAS =
      PublicOpenAPI.PHONE_NUMBER.model().getComponents().getSchemas();

  @Test
  void eachModelHasExactlyItsSchemaFields() {
    Map<Schema<?>, Class<?>> models = new LinkedHashMap<>();
    for (String[] pair :
        new String[][] {
          {"GetPhoneNumberResponse", "GetPhoneNumberResponse"},
          {"GetPhoneNumberResponseBillingIdentity", "GetPhoneNumberResponseBillingIdentity"},
          {"PublicListPhoneNumberResponse", "PublicListPhoneNumberResponse"},
          {"PublicIncomingCalls", "PublicIncomingCalls"},
          {"IncomingCallsExtension", "IncomingCallsExtension"},
          {"IncomingCallsPhoneNumber", "IncomingCallsPhoneNumber"},
          {"IncomingCallsIVR", "IncomingCallsIvr"},
          {"PublicHolidays", "PublicHolidays"},
          {"PublicHoliday", "PublicHoliday"},
          {"FixedHoliday", "FixedHoliday"},
          {"Schedule", "Schedule"},
          {"TimeInterval", "TimeInterval"},
          {"GeneralSettings", "GeneralSettings"},
          {"Owner", "Owner"},
          {"OwnerAuthGroup", "OwnerAuthGroup"},
          {"FaxSettings", "FaxSettings"},
          {"FaxNotificationEmail", "FaxNotificationEmail"},
          {"ValidateEmergencyAddressResponse", "ValidateEmergencyAddressResponse"},
          {"Suggestion", "Suggestion"},
          {"Address", "Address"}
        }) {
      models.put(SCHEMAS.get(pair[0]), classOf(pair[1]));
    }
    // The answer's fax notification has no schema name: the service calls it FaxNotification.
    Schema<?> notification = (Schema<?>) SCHEMAS.get("FaxSettings").getProperties().get("notification");
    models.put(notification, FaxNotification.class);
    // Its recipients are the same fields as FaxNotificationEmail.
    Schema<?> recipient =
        ((Schema<?>) notification.getProperties().get("email_list")).getItems();
    models.put(recipient, FaxNotificationEmail.class);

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
        if (property != null && Boolean.TRUE.equals(property.getNullable())) {
          assertEquals(false, field.getType().isPrimitive(), where + "." + name.value() + " is nullable");
        }
        if (property != null && "int64".equals(property.getFormat())) {
          assertEquals(long.class, field.getType(), where + "." + name.value() + " is int64");
        }
      }
      assertEquals(new TreeSet<>(properties.keySet()), java, where);
    }
  }

  @Test
  void eachEnumHasExactlyItsSchemaValues() {
    assertEnum(PhoneNumberType.class, enumOf("GetPhoneNumberResponse", "type"));
    assertEnum(PhoneNumberStatus.class, enumOf("GetPhoneNumberResponse", "status"));
    assertEnum(DestinationType.class, enumOf("PublicIncomingCalls", "destination_type"));
    assertEnum(HolidayType.class, enumOf("PublicHoliday", "type"));
    assertEnum(Operator.class, enumOf("PublicOperation", "operator"));
    List<String> sort = enumOf("PublicSort", "field_name");
    assertEquals(true, sort.remove(""), "an empty sort field sorts by phone_number_e164");
    // org_id is not offered: the library always lists your organization.
    assertEquals(true, sort.remove("org_id"));
    assertEnum(PhoneNumberSortField.class, sort);
  }

  @Test
  void everyFilterFieldButOrgIdHasItsSetter() {
    List<String> fields = enumOf("PublicOperation", "field_name");
    assertEquals(true, fields.remove("org_id"));
    TreeSet<String> setters = new TreeSet<>();
    for (java.lang.reflect.Method method : ListPhoneNumberRequest.Builder.class.getDeclaredMethods()) {
      String name = method.getName();
      if (java.lang.reflect.Modifier.isPublic(method.getModifiers())
          && name.startsWith("set")
          && !name.equals("setSort")
          && !name.equals("setNbPerPage")
          && !name.equals("setPage")) {
        setters.add(name);
      }
    }
    TreeSet<String> expected = new TreeSet<>();
    for (String field : fields) {
      StringBuilder setter = new StringBuilder("set");
      for (String part : field.split("_")) {
        setter.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
      }
      expected.add(setter.toString());
    }
    assertEquals(expected, setters);
  }

  private static Class<?> classOf(String simpleName) {
    if (simpleName.equals("Address")) {
      return Address.class;
    }
    try {
      return Class.forName("io.ubik.phonenumber." + simpleName);
    } catch (ClassNotFoundException e) {
      throw new AssertionError(e);
    }
  }

  private static List<String> enumOf(String schema, String property) {
    List<String> values = new ArrayList<>();
    for (Object value : ((Schema<?>) SCHEMAS.get(schema).getProperties().get(property)).getEnum()) {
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
