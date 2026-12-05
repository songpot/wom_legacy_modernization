package com.cat.wom.api.basedata;

import com.cat.wom.api.web.PageResponse;
import com.cat.wom.application.basedata.ReferenceCodeService;
import com.cat.wom.domain.basedata.ReferenceCode;
import com.cat.wom.domain.shared.PageRequest;
import com.cat.wom.domain.shared.PageResult;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/ui/v1/reference-codes")
public class ReferenceCodeController {

    private final ReferenceCodeService service;

    public ReferenceCodeController(ReferenceCodeService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<ReferenceCodeResponse> search(
            @RequestParam(required = false) Long referenceTypeId,
            @RequestParam(required = false) String codeLabel,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        PageResult<ReferenceCode> result = service.search(referenceTypeId, codeLabel,
                PageRequest.of(page, size, "referenceCode", "asc"));
        return new PageResponse<>(result.items().stream().map(ReferenceCodeResponse::from).toList(),
                result.total(), result.page(), result.size());
    }

    @GetMapping("/by-type/{referenceTypeId}")
    public List<ReferenceCodeResponse> listByType(@PathVariable long referenceTypeId) {
        return service.listByType(referenceTypeId).stream().map(ReferenceCodeResponse::from).toList();
    }

    @GetMapping("/{referenceTypeId}/{referenceCode}")
    public ReferenceCodeResponse get(@PathVariable long referenceTypeId, @PathVariable long referenceCode) {
        return ReferenceCodeResponse.from(service.get(referenceTypeId, referenceCode));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReferenceCodeResponse create(@Valid @RequestBody ReferenceCodeRequest request) {
        return ReferenceCodeResponse.from(service.create(request.referenceTypeId(), request.fullName(),
                request.shortName(), request.detail(), request.childAttributeTypeId(), request.enabled()));
    }

    @PutMapping("/{referenceTypeId}/{referenceCode}")
    public ReferenceCodeResponse update(@PathVariable long referenceTypeId, @PathVariable long referenceCode,
                                        @Valid @RequestBody ReferenceCodeRequest request) {
        return ReferenceCodeResponse.from(service.update(referenceTypeId, referenceCode, request.fullName(),
                request.shortName(), request.detail(), request.childAttributeTypeId(), request.enabled()));
    }

    /** Safe POC delete = disable (valid_ind_code = 0), audited as SOFT_DELETE. */
    @DeleteMapping("/{referenceTypeId}/{referenceCode}")
    public ReferenceCodeResponse disable(@PathVariable long referenceTypeId, @PathVariable long referenceCode) {
        return ReferenceCodeResponse.from(service.disable(referenceTypeId, referenceCode));
    }

    public record ReferenceCodeRequest(
            long referenceTypeId,
            @NotBlank @Size(max = 255) String fullName,
            @NotBlank @Size(max = 255) String shortName,
            @Size(max = 510) String detail,
            Long childAttributeTypeId,
            Boolean enabled) {
    }

    public record ReferenceCodeResponse(long referenceTypeId, long referenceCode, String fullName, String shortName,
                                        String detail, boolean enabled, Long childAttributeTypeId,
                                        LocalDateTime lastModified) {
        static ReferenceCodeResponse from(ReferenceCode code) {
            return new ReferenceCodeResponse(code.referenceTypeId(), code.referenceCode(), code.codeLabel(),
                    code.abbreviation(), code.description(), code.enabled(), code.childAttributeTypeId(),
                    code.lastModified());
        }
    }
}
