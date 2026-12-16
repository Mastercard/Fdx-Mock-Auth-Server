package com.mastercard.fdx.mock.oauth2.server.consent;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/** FDX v6.5 {@code HateoasLink}. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class HateoasLink {
	private String href;
	private String action;
	private String rel;
	private List<String> types;
}
