package com.goodyear.xiot.system.srv.web.frontend.notice.email;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;

public class MailRequest {
    private Message message;
    private String saveToSentItems;

    public Message getMessage() {
        return message;
    }

    public void setMessage(Message message) {
        this.message = message;
    }

    public String getSaveToSentItems() {
        return saveToSentItems;
    }

    public void setSaveToSentItems(String saveToSentItems) {
        this.saveToSentItems = saveToSentItems;
    }

    public static class Message {
        private String subject;
        private Body body;
        private List<Recipient> toRecipients;

        public String getSubject() {
            return subject;
        }

        public void setSubject(String subject) {
            this.subject = subject;
        }

        public Body getBody() {
            return body;
        }

        public void setBody(Body body) {
            this.body = body;
        }

        public List<Recipient> getToRecipients() {
            return toRecipients;
        }

        public void setToRecipients(List<Recipient> toRecipients) {
            this.toRecipients = toRecipients;
        }

        public static class Body {
            private String contentType;
            private String content;

            public String getContentType() {
                return contentType;
            }

            public void setContentType(String contentType) {
                this.contentType = contentType;
            }

            public String getContent() {
                return content;
            }

            public void setContent(String content) {
                this.content = content;
            }
        }
    }

    public static class Recipient {
        private EmailAddress emailAddress;

        public EmailAddress getEmailAddress() {
            return emailAddress;
        }

        public void setEmailAddress(EmailAddress emailAddress) {
            this.emailAddress = emailAddress;
        }

        public static class EmailAddress {
            private String address;

            public String getAddress() {
                return address;
            }

            public void setAddress(String address) {
                this.address = address;
            }
        }
    }

    // 创建邮件请求的便捷方法
    public static MailRequest createDefaultMailRequest(List<String> receivers, String subject, String content) {

        MailRequest request = new MailRequest();

        //subject
        Message message = new Message();
        message.setSubject(subject);

        //content
        Message.Body body = new Message.Body();
        body.setContentType("Text");
        body.setContent(content);
        message.setBody(body);

        // 设置收件人
        List<Recipient> recipientList = new ArrayList<>();
        for(String receiver : receivers){
            Recipient recipient = new Recipient();
            Recipient.EmailAddress emailAddress = new Recipient.EmailAddress();
            emailAddress.setAddress(receiver);
            recipient.setEmailAddress(emailAddress);
            recipientList.add(recipient);
        }

        message.setToRecipients(recipientList);
        request.setMessage(message);
        request.setSaveToSentItems("true");

        return request;
    }

    // 转换为JSON字符串的方法
    public String toJson() {
        try {
            ObjectMapper mapper = new ObjectMapper();
            return mapper.writeValueAsString(this);
        } catch (Exception e) {
            throw new RuntimeException("转换为JSON失败", e);
        }
    }
}
