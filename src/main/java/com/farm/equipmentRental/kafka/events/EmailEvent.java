package com.farm.equipmentRental.kafka.events;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class EmailEvent {

    private String to;
    private String subject;
    private String body;
}
