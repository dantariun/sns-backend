package com.showme.user.auth.sms;

public interface SmsSender {

    void send(String phoneNo, String message);
}
