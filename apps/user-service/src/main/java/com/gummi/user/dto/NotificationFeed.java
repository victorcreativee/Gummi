package com.gummi.user.dto;

import com.gummi.user.model.Notification;

import java.util.List;

public record NotificationFeed(List<Notification> notifications, long unread) {
}
