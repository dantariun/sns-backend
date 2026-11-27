package com.showme.core.notification.push;

public interface PushSender {

    PushResult send(PushMessage message);
}
