package com.awd.dons.service;

import com.awd.dons.dto.DonateurRequest;
import com.awd.dons.dto.DonateurResponse;
import com.awd.dons.entity.Donateur;
import com.awd.dons.mapper.DonateurMapper;
import com.awd.dons.repository.DonateurRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DonateurService {

    private final DonateurRepository donateurRepository;

    public DonateurResponse creer(DonateurRequest req) {
        if (donateurRepository.existsByEmailIgnoreCase(req.email().trim())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Un donateur existe déjà avec l'e-mail " + req.email());
        }
        Donateur d = new Donateur();
        DonateurMapper.copier(req, d);
        d.setDateInscription(LocalDate.now());
        Donateur enregistre = donateurRepository.save(d);
        return DonateurMapper.toResponse(enregistre);
    }

    public List<DonateurResponse> lister() {
        return donateurRepository.findAll()
                .stream()
                .map(DonateurMapper::toResponse)
                .toList();
    }

    public DonateurResponse getById(String id) {
        return DonateurMapper.toResponse(getEntity(id));
    }

    public DonateurResponse modifier(String id, DonateurRequest req) {
        Donateur d = getEntity(id);
        String nouvelEmail = req.email().trim();
        if (!d.getEmail().equalsIgnoreCase(nouvelEmail)
                && donateurRepository.existsByEmailIgnoreCase(nouvelEmail)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Un autre donateur utilise déjà l'e-mail " + req.email());
        }
        DonateurMapper.copier(req, d);
        return DonateurMapper.toResponse(donateurRepository.save(d));
    }

    public void supprimer(String id) {
        Donateur d = getEntity(id);
        donateurRepository.delete(d);
    }

    public Donateur getEntity(String id) {
        return donateurRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Donateur " + id + " introuvable"));
    }
}