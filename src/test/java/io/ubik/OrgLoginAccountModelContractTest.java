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
import io.ubik.loginaccount.GetGroupResponse;
import io.ubik.loginaccount.GetUserResponse;
import io.ubik.loginaccount.GroupInList;
import io.ubik.loginaccount.GroupMember;
import io.ubik.loginaccount.GroupSortField;
import io.ubik.loginaccount.ListGroupRequest;
import io.ubik.loginaccount.ListGroupResponse;
import io.ubik.loginaccount.ListUserRequest;
import io.ubik.loginaccount.ListUserResponse;
import io.ubik.loginaccount.MfaConfig;
import io.ubik.loginaccount.MfaMethod;
import io.ubik.loginaccount.PictureSource;
import io.ubik.loginaccount.UserGroup;
import io.ubik.loginaccount.UserSortField;
import io.ubik.org.Activation;
import io.ubik.org.Address;
import io.ubik.org.BillingIdentity;
import io.ubik.org.GetOrgResponse;
import io.ubik.org.ListBillingIdentityResponse;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/**
 * Each organization and login account model holds exactly the fields of its schema in
 * the public organization and authentication OpenAPI files, and each enum
 * exactly its values.
 */
class OrgLoginAccountModelContractTest {

  @Test
  void eachModelHasExactlyItsSchemaFields() {
    Map<String, Class<?>> org = new LinkedHashMap<>();
    org.put("GetOrgResponse", GetOrgResponse.class);
    org.put("Address", Address.class);
    org.put("BillingIdentity", BillingIdentity.class);
    org.put("ListBillingIdentityResponse", ListBillingIdentityResponse.class);
    assertModels(PublicOpenAPI.ORG, org);
    Map<String, Class<?>> account = new LinkedHashMap<>();
    account.put("GetUserResponse", GetUserResponse.class);
    account.put("ListUserResponse", ListUserResponse.class);
    account.put("MFAConfig", MfaConfig.class);
    account.put("UserGroup", UserGroup.class);
    account.put("GetGroupResponse", GetGroupResponse.class);
    account.put("GroupInList", GroupInList.class);
    account.put("GroupMember", GroupMember.class);
    account.put("ListGroupResponse", ListGroupResponse.class);
    assertModels(PublicOpenAPI.AUTH, account);
  }

  @Test
  void eachEnumHasExactlyItsSchemaValues() {
    Map<String, Schema> org = PublicOpenAPI.ORG.model().getComponents().getSchemas();
    assertEnum(Activation.class, values(org.get("Activation").getEnum()));
    Map<String, Schema> auth = PublicOpenAPI.AUTH.model().getComponents().getSchemas();
    assertEnum(MfaMethod.class, values(property(auth, "MFAConfig", "method").getEnum()));
    assertEnum(PictureSource.class, values(property(auth, "GetUserResponse", "picture_source").getEnum()));
    assertEnum(Operator.class, values(property(auth, "Operation", "operator").getEnum()));
    // The sort also accepts "", which sorts by email: the library sends email.
    List<String> sort = values(property(auth, "Sort", "field_name").getEnum());
    assertEquals(true, sort.remove(""));
    assertEnum(UserSortField.class, sort);
    // Every field the list filters on has its setter in ListUserRequest: one call of each setter
    // sends exactly the yaml's filter fields.
    String body =
        ListUserRequest.newBuilder()
            .setEmail(Operator.EQUAL, "a@example.com")
            .setFullname(Operator.EQUAL, "A")
            .setLastActivityTimestampMilli(Operator.EQUAL, 0L)
            .build()
            .toJson("org", 1);
    TreeSet<String> sent = new TreeSet<>();
    for (com.google.gson.JsonElement operation :
        com.google.gson.JsonParser.parseString(body).getAsJsonObject()
            .getAsJsonObject("list_query").getAsJsonObject("filter")
            .getAsJsonArray("operation_list")) {
      sent.add(operation.getAsJsonObject().get("field_name").getAsString());
    }
    assertEquals(new TreeSet<>(values(property(auth, "Operation", "field_name").getEnum())), sent);
    assertEquals(3, filterSetterCount(), "one filter setter per field");
  }

  @Test
  void theGroupsListTakesTheFilesFieldsAndOperators() {
    Map<String, Schema> auth = PublicOpenAPI.AUTH.model().getComponents().getSchemas();
    assertEnum(Operator.class, values(property(auth, "GroupOperation", "operator").getEnum()));
    // The sort also accepts "", which sorts by name: the library sends name.
    List<String> sort = values(property(auth, "GroupSort", "field_name").getEnum());
    assertEquals(true, sort.remove(""));
    assertEnum(GroupSortField.class, sort);
    String body =
        ListGroupRequest.newBuilder()
            .setId(Operator.EQUAL, "id-1")
            .setName(Operator.EQUAL, "Reception")
            .setBillingIdentityId(Operator.EQUAL, "")
            .setCreationTimestampMilli(Operator.EQUAL, 0L)
            .build()
            .toJson("org", 1);
    TreeSet<String> sent = new TreeSet<>();
    for (com.google.gson.JsonElement operation :
        com.google.gson.JsonParser.parseString(body).getAsJsonObject()
            .getAsJsonObject("list_query").getAsJsonObject("filter")
            .getAsJsonArray("operation_list")) {
      sent.add(operation.getAsJsonObject().get("field_name").getAsString());
    }
    assertEquals(new TreeSet<>(values(property(auth, "GroupOperation", "field_name").getEnum())), sent);
  }

  private static void assertModels(PublicOpenAPI file, Map<String, Class<?>> models) {
    Map<String, Schema> schemas = file.model().getComponents().getSchemas();
    for (Map.Entry<String, Class<?>> model : models.entrySet()) {
      Map<String, Schema> properties = schemas.get(model.getKey()).getProperties();
      TreeSet<String> java = new TreeSet<>();
      for (Field field : model.getValue().getDeclaredFields()) {
        SerializedName name = field.getAnnotation(SerializedName.class);
        if (name == null) {
          continue;
        }
        java.add(name.value());
        Schema<?> property = properties.get(name.value());
        String where = model.getKey() + "." + name.value();
        if (property != null && Boolean.TRUE.equals(property.getNullable())) {
          assertEquals(false, field.getType().isPrimitive(), where + " is nullable");
        }
        if (property != null && "integer".equals(property.getType())) {
          assertEquals(true, field.getType() == long.class, where + " is a whole number: long");
        }
      }
      assertEquals(new TreeSet<>(properties.keySet()), java, model.getKey());
    }
  }

  private static int filterSetterCount() {
    TreeSet<String> names = new TreeSet<>();
    for (java.lang.reflect.Method method : ListUserRequest.Builder.class.getDeclaredMethods()) {
      String name = method.getName();
      if (java.lang.reflect.Modifier.isPublic(method.getModifiers())
          && name.startsWith("set")
          && !name.equals("setSort")
          && !name.equals("setNbPerPage")
          && !name.equals("setPage")) {
        names.add(name);
      }
    }
    return names.size();
  }

  private static Schema<?> property(Map<String, Schema> schemas, String schema, String name) {
    return (Schema<?>) schemas.get(schema).getProperties().get(name);
  }

  private static List<String> values(List<?> raw) {
    List<String> out = new ArrayList<>();
    for (Object value : raw) {
      out.add(String.valueOf(value));
    }
    return out;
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
