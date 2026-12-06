package br.com.gestaoobras.api.service.chat.tools;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.stream.Collectors;

/** Aplica nas ações da IA exatamente as mesmas regras de Bean Validation dos endpoints REST. */
@Component
@RequiredArgsConstructor
class ValidacaoDto {

    private final Validator validator;

    <T> T validar(T dto) {
        Set<ConstraintViolation<T>> erros = validator.validate(dto);
        if (!erros.isEmpty()) {
            throw new FerramentaInvalidaException(erros.stream()
                    .map(ConstraintViolation::getMessage)
                    .sorted()
                    .collect(Collectors.joining(" ")));
        }
        return dto;
    }
}
