package org.ugop.app.api.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.*;
import org.ugop.app.api.dto.CreateMemberRequest;
import org.ugop.app.api.dto.MemberRequest;
import org.ugop.app.api.dto.MemberResponse;
import org.ugop.app.application.service.MemberService;
import org.ugop.app.infrastructure.storage.FileStorageService.StoredRegistrationForm;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/v1/members")
@RequiredArgsConstructor
@Tag(name = "2. Adhérents", description = "Gestion des membres de l'association")
public class MemberController {

    private final MemberService memberService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'COLLABORATOR')")
    @Operation(summary = "Lister les adhérents", description = "Retourne la liste complète des membres.")
    public ResponseEntity<List<MemberResponse>> getAllMembers() {
        return ResponseEntity.ok(memberService.getAllMembers());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtenir un adhérent par ID")
    public ResponseEntity<MemberResponse> getMemberById(@PathVariable Long id) {
        return ResponseEntity.ok(memberService.getMemberById(id));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN', 'COLLABORATOR')")
    @Operation(summary = "Créer un adhérent", description = "Crée un adhérent avec son foyer et permet de joindre un formulaire PDF ou une image.")
    public ResponseEntity<MemberResponse> createMember(
            @RequestPart("member") @Valid CreateMemberRequest request,
            @Parameter(description = "Formulaire d'inscription facultatif (PDF, PNG ou JPEG, 10 Mo maximum)")
            @RequestPart(value = "registrationForm", required = false) MultipartFile registrationForm)
            throws IOException {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(memberService.createMember(request, registrationForm));
    }

    @GetMapping("/{id}/registration-form")
    @PreAuthorize("hasAnyRole('ADMIN', 'COLLABORATOR')")
    @Operation(summary = "Télécharger le formulaire d'inscription d'un adhérent")
    public ResponseEntity<byte[]> getRegistrationForm(@PathVariable Long id) throws IOException {
        StoredRegistrationForm form = memberService.getRegistrationForm(id);
        return ResponseEntity.ok()
                .contentType(form.mediaType())
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(form.filename()).build().toString())
                .body(form.content());
    }

    @PatchMapping("/{id}/validate")
    @PreAuthorize("hasAnyRole('ADMIN', 'COLLABORATOR')")
    @Operation(summary = "Valider une adhésion en attente")
    public ResponseEntity<MemberResponse> validateMember(@PathVariable Long id) {
        return ResponseEntity.ok(memberService.validateMember(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'COLLABORATOR')")
    @Operation(summary = "Mettre à jour un adhérent")
    public ResponseEntity<MemberResponse> updateMember(@PathVariable Long id, @Valid @RequestBody MemberRequest request) {
        return ResponseEntity.ok(memberService.updateMember(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Supprimer un adhérent (ADMIN uniquement)")
    public ResponseEntity<Void> deleteMember(@PathVariable Long id) {
        memberService.deleteMember(id);
        return ResponseEntity.noContent().build();
    }
}