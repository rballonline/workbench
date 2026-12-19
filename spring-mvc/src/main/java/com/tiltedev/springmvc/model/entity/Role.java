package com.tiltedev.springmvc.model.entity;

import java.util.Set;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.MappedCollection;
import org.springframework.data.relational.core.mapping.Table;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Table("app_role")
public class Role {

  @Id private String name;

  @MappedCollection(idColumn = "role_name")
  private Set<RolePermission> permissions = Set.of();
}
