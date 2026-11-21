package com.sicmagroup.gpr.service.externalRecourse;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.crossstore.ChangeSetPersister.NotFoundException;
import org.springframework.stereotype.Service;

import com.sicmagroup.gpr.domain.model.ExternalRecourse;
import com.sicmagroup.gpr.domain.model.Objet;
import com.sicmagroup.gpr.repository.ExternalRecourseRepository;
import com.sicmagroup.gpr.utils.Libelles;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ExternalRecourseServiceImpl implements ExternalRecourseService {

    private final ExternalRecourseRepository repository;

    @Override
    public List<ExternalRecourse> getAll() {
        return repository.findByIsDeleted(false);
    }

    @Override
    public List<ExternalRecourse> getAllDeleted() {
        return repository.findByIsDeleted(true);
    }

    @Override
    public ExternalRecourse getById(Long id) throws Exception {
        return repository.findById(id).orElseThrow(() -> new Exception("Le recours externe n'existe pas"));
    }

    @Override
    public ExternalRecourse saveExternalRecourse(ExternalRecourse externalRecourse) {
        // Seulement pour un nouveau recours : ce même enregistrement sert aussi au passage en contentieux
        // (recours existants réenregistrés), qui ne doit jamais être bloqué par d'anciens doublons de la base.
        if (externalRecourse.getId() == null) {
            refuserLibelleEnDouble(externalRecourse);
        }
        return repository.save(externalRecourse);
    }

    @Override
    public ExternalRecourse updateExternalRecourse(ExternalRecourse externalRecourse) {
        // Contrôle seulement si le libellé change : modifier la description d'un ancien doublon reste possible.
        String ancienLibelle = externalRecourse.getId() == null ? null
                : repository.findById(externalRecourse.getId()).map(ExternalRecourse::getLibelle).orElse(null);
        if (!Libelles.memes(ancienLibelle, externalRecourse.getLibelle())) {
            refuserLibelleEnDouble(externalRecourse);
        }
        return repository.save(externalRecourse);
    }

    // Deux recours externes ne peuvent pas avoir le même libellé (casse, accents et espaces ignorés).
    // L'exception est déjà traduite par le contrôleur en « Une configuration avec le même libellé existe déjà ».
    private void refuserLibelleEnDouble(ExternalRecourse externalRecourse) {
        if (externalRecourse.getLibelle() != null) {
            externalRecourse.setLibelle(externalRecourse.getLibelle().trim());
        }
        boolean existe = repository.findByIsDeleted(false).stream()
                .anyMatch(r -> !Objects.equals(r.getId(), externalRecourse.getId())
                        && Libelles.memes(r.getLibelle(), externalRecourse.getLibelle()));
        if (existe) {
            throw new DataIntegrityViolationException("Libellé de recours externe déjà utilisé");
        }
    }

    @Override
    public ExternalRecourse deleteTempExternalRecourse(Long id) throws NotFoundException {
        ExternalRecourse externalRecourse = repository.findById(id).orElseThrow(() -> new NotFoundException());
        externalRecourse.setDeleted(true);
        externalRecourse.setDeletedAt(LocalDateTime.now());
        externalRecourse = repository.save(externalRecourse);
        return externalRecourse;
    }

    @Override
    public void deleteExternalRecourse(ExternalRecourse externalRecourse) throws Exception {
        try {
            repository.delete(externalRecourse);
        } catch (Exception e) {
            throw new Exception(
                    "Impossible de supprimer cet recours externe car il intervient dans plusieurs opérations.");
        }
    }

    @Override
    public ExternalRecourse getDeletedById(Long id, boolean deleted) throws NotFoundException {
        return repository.findByIdAndIsDeleted(id, deleted).orElseThrow(() -> new NotFoundException());
    }

}
