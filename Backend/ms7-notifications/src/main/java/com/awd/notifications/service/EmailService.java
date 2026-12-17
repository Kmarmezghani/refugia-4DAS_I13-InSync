package com.awd.notifications.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${notifications.mail.from}")
    private String expediteur;

    public void envoyer(String destinataire, String sujet, String texte) {
        SimpleMailMessage mail = new SimpleMailMessage();
        mail.setFrom(expediteur);
        mail.setTo(destinataire);
        mail.setSubject(sujet);
        mail.setText(texte);
        mailSender.send(mail);
    }
}
