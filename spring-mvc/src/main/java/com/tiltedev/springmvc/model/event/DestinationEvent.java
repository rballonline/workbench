package com.tiltedev.springmvc.model.event;

import com.tiltedev.springmvc.model.entity.Destination;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class DestinationEvent {

  public enum Action {
    CREATED,
    UPDATED,
    DELETED
  }

  private Action action;
  private Destination destination;
}
