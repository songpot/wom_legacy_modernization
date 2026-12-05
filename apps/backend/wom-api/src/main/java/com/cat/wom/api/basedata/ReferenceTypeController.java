package com.cat.wom.api.basedata;

import com.cat.wom.api.web.PageResponse;
import com.cat.wom.application.basedata.ReferenceTypeService;
import com.cat.wom.domain.basedata.ReferenceType;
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

@RestController
@RequestMapping("/api/ui/v1/reference-types")
public class ReferenceTypeController {

    private final ReferenceTypeService service;

    public ReferenceTypeController(ReferenceTypeService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<ReferenceTypeResponse> search(
            @RequestParam(required = false) String typeLabel,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        PageResult<ReferenceType> result = service.search(typeLabel, PageRequest.of(page, size, "typeId", "asc"));
        return new PageResponse<>(result.items().stream().map(ReferenceTypeResponse::from).toList(),
                result.total(), result.page(), result.size());
    }

    @GetMapping("/{typeId}")
    public ReferenceTypeResponse get(@PathVariable long typeId) {
        return ReferenceTypeResponse.from(service.get(typeId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReferenceTypeResponse create(@Valid @RequestBody ReferenceTypeRequest request) {
        return ReferenceTypeResponse.from(
                service.create(request.typeLabel(), request.abbreviation(), request.description()));
    }

    @PutMapping("/{typeId}")
    public ReferenceTypeResponse update(@PathVariable long typeId, @Valid @RequestBody ReferenceTypeRequest request) {
        return ReferenceTypeResponse.from(
                service.update(typeId, request.typeLabel(), request.abbreviation(), request.description()));
    }

    @DeleteMapping("/{typeId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long typeId) {
        service.delete(typeId);
    }

    public record ReferenceTypeRequest(
            @NotBlank @Size(max = 255) String typeLabel,
            @NotBlank @Size(max = 255) String abbreviation,
            @NotBlank @Size(max = 510) String description) {
    }

    public record ReferenceTypeResponse(long typeId, String typeLabel, String abbreviation, String description,
                                        LocalDateTime lastModified) {
        static ReferenceTypeResponse from(ReferenceType type) {
            return new ReferenceTypeResponse(type.typeId(), type.typeLabel(), type.abbreviation(),
                    type.description(), type.lastModified());
        }
    }
}
