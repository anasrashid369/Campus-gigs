/**
 * Data passed from services to the JavaFX screens.
 * <ul>
 *   <li>Every DTO is an immutable Java record.</li>
 *   <li>A DTO never contains a password hash or any other secret.</li>
 *   <li>Screens only receive DTOs; {@code model} records never reach the presentation layer.</li>
 * </ul>
 */
package com.campusgigs.dto;
