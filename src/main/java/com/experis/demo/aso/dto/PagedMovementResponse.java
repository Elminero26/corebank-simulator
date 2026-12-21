package com.experis.demo.aso.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import org.springframework.data.domain.Page;

@Schema(name = "PagedMovementResponse", description = "Respuesta paginada de transacciones bancarias de una cuenta")
public record PagedMovementResponse(

		@Schema(description = "Transacciones de la página actual")
		List<MovementResponse> data,

		@Schema(description = "Metadatos de paginación")
		PaginationMetadata pagination

) {

	public static PagedMovementResponse fromPage(Page<MovementResponse> page) {
		return new PagedMovementResponse(
				page.getContent(),
				new PaginationMetadata(
						page.getNumber(),
						page.getSize(),
						page.getTotalElements(),
						page.getTotalPages(),
						page.isFirst(),
						page.isLast(),
						page.hasNext(),
						page.hasPrevious()
				)
		);
	}

}
