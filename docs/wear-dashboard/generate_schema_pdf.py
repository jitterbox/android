#!/usr/bin/env python3
"""Generate Wear Dashboard schema reference PDF."""

from __future__ import annotations

from fpdf import FPDF


class SchemaPdf(FPDF):
    def effective_width(self) -> float:
        return self.w - self.l_margin - self.r_margin

    def header(self) -> None:
        self.set_font("Helvetica", "I", 8)
        self.set_text_color(100, 100, 100)
        self.cell(0, 8, "Home Assistant Companion - Wear Dashboard Schema Reference", align="R")
        self.ln(4)

    def footer(self) -> None:
        self.set_y(-12)
        self.set_font("Helvetica", "I", 8)
        self.set_text_color(100, 100, 100)
        self.cell(0, 8, f"Page {self.page_no()}", align="C")

    def section_title(self, title: str) -> None:
        self.ln(4)
        self.set_font("Helvetica", "B", 14)
        self.set_text_color(41, 128, 185)
        self.multi_cell(self.effective_width(), 8, title)
        self.set_text_color(0, 0, 0)
        self.ln(2)

    def subsection_title(self, title: str) -> None:
        self.ln(2)
        self.set_font("Helvetica", "B", 11)
        self.multi_cell(self.effective_width(), 6, title)
        self.ln(1)

    def body(self, text: str) -> None:
        self.set_font("Helvetica", "", 10)
        self.multi_cell(self.effective_width(), 5, text)
        self.ln(1)

    def bullet(self, text: str) -> None:
        self.set_font("Helvetica", "", 10)
        self.multi_cell(self.effective_width(), 5, f"  - {text}")

    def code_block(self, text: str) -> None:
        self.set_fill_color(245, 245, 245)
        self.set_font("Courier", "", 8)
        for line in text.strip().split("\n"):
            self.cell(0, 4, "  " + line, ln=True, fill=True)
        self.ln(2)
        self.set_font("Helvetica", "", 10)

    def table(self, headers: list[str], rows: list[list[str]], col_widths: list[int] | None = None) -> None:
        if col_widths is None:
            width = self.effective_width() / len(headers)
            col_widths = [int(width)] * len(headers)
        self.set_font("Helvetica", "B", 9)
        self.set_fill_color(230, 240, 250)
        for i, header in enumerate(headers):
            self.cell(col_widths[i], 6, header, border=1, fill=True)
        self.ln()
        self.set_font("Helvetica", "", 8)
        fill = False
        for row in rows:
            if fill:
                self.set_fill_color(248, 248, 248)
            else:
                self.set_fill_color(255, 255, 255)
            max_lines = 1
            cell_lines: list[list[str]] = []
            for i, cell in enumerate(row):
                lines = self.multi_cell(col_widths[i], 4, cell, split_only=True)
                cell_lines.append(lines)
                max_lines = max(max_lines, len(lines))
            row_height = max_lines * 4
            x_start = self.get_x()
            y_start = self.get_y()
            if y_start + row_height > 280:
                self.add_page()
                y_start = self.get_y()
            for i, lines in enumerate(cell_lines):
                x = x_start + sum(col_widths[:i])
                self.set_xy(x, y_start)
                self.multi_cell(col_widths[i], 4, "\n".join(lines), border=1, fill=fill)
            self.set_xy(x_start, y_start + row_height)
            fill = not fill
        self.ln(3)


def build_pdf(output_path: str) -> None:
    pdf = SchemaPdf()
    pdf.set_auto_page_break(auto=True, margin=15)
    pdf.add_page()

    pdf.set_font("Helvetica", "B", 20)
    pdf.multi_cell(pdf.effective_width(), 10, "Wear Dashboard Schema Reference")
    pdf.set_font("Helvetica", "", 11)
    pdf.multi_cell(
        pdf.effective_width(),
        6,
        "Declarative JSON dashboards for Home Assistant Companion on Wear OS. "
        "Managed on the phone, synced to the watch, rendered on tiles (ProtoLayout) "
        "and in the full dashboard app (Jetpack Compose).",
    )
    pdf.ln(3)
    pdf.body("Schema version: 1  |  Property names: camelCase  |  Polymorphic types use a \"type\" discriminator")
    pdf.body("Unknown JSON keys are ignored on read for forward compatibility.")

    pdf.section_title("1. Top-Level Configuration")
    pdf.table(
        ["Field", "Type", "Required", "Description"],
        [
            ["version", "integer", "No (default 1)", "Schema version; only version 1 is supported"],
            ["id", "string", "Yes", "Unique dashboard identifier (non-blank)"],
            ["title", "string", "No", "Display title shown in phone settings"],
            ["pages", "array", "Yes", "At least one page definition"],
            ["surfaces", "object", "No", "Maps tile, app, and ongoing activity to pages"],
            ["refreshPolicy", "object", "No", "When state is refreshed (default: on_enter)"],
        ],
        [28, 22, 28, 112],
    )

    pdf.section_title("2. Surfaces")
    pdf.body(
        "Surfaces connect a dashboard to a Wear OS presentation context. Each surface "
        "references a page id that must exist in pages."
    )
    pdf.table(
        ["Surface", "JSON path", "Fields", "Purpose"],
        [
            ["Tile", "surfaces.tile", "page: string", "Wear OS tile (ProtoLayout renderer)"],
            ["App", "surfaces.app", "startPage: string", "Full-screen Compose dashboard entry"],
            ["Ongoing Activity", "surfaces.ongoingActivity", "page: string", "Ongoing Activity / Live Update (API 30+)"],
        ],
        [32, 38, 42, 78],
    )

    pdf.section_title("3. Pages")
    pdf.table(
        ["Field", "Type", "Description"],
        [
            ["id", "string", "Unique page id within the dashboard (non-blank, no duplicates)"],
            ["title", "string?", "Optional page title"],
            ["root", "component", "Root component of the page layout tree"],
        ],
        [28, 22, 140],
    )

    pdf.section_title("4. Component Types")
    pdf.body(
        "Every component may include optional shared fields: id, visible, tapAction, holdAction. "
        "holdAction is defined in the schema but not yet rendered or executed."
    )
    pdf.subsection_title("4.1 Shared Component Fields")
    pdf.table(
        ["Field", "Type", "Description"],
        [
            ["id", "string?", "Identifier for actions and icon resources"],
            ["visible", "binding?", "Hide when resolved value is falsy (see Section 8)"],
            ["tapAction", "action?", "Primary tap interaction"],
            ["holdAction", "action?", "Long-press (schema only; not implemented yet)"],
        ],
        [30, 24, 136],
    )

    pdf.subsection_title("4.2 text")
    pdf.table(
        ["Field", "Type", "Description"],
        [["text", "binding", "Text content to display"]],
        [30, 24, 136],
    )
    pdf.body("Rendering: Tile - 14sp Text, max 4 lines. App - Compose Text.")

    pdf.subsection_title("4.3 icon")
    pdf.table(
        ["Field", "Type", "Description"],
        [["icon", "binding", "MDI icon name, e.g. mdi:lightbulb or mdi:lock"]],
        [30, 24, 136],
    )
    pdf.body("Rendering: 24dp Material Design icon. Value must resolve to an mdi: name.")

    pdf.subsection_title("4.4 button")
    pdf.table(
        ["Field", "Type", "Description"],
        [
            ["text", "binding?", "Button label (at least text or icon required)"],
            ["icon", "binding?", "Optional MDI icon"],
        ],
        [30, 24, 136],
    )
    pdf.body(
        "Rendering: Tile - icon-only shows 48dp box; text shows CompactChip or plain Text. "
        "App - Compose Button with label."
    )

    pdf.subsection_title("4.5 status_chip")
    pdf.table(
        ["Field", "Type", "Description"],
        [
            ["state", "binding", "Primary state value (typically entity_state)"],
            ["label", "binding?", "Optional prefix label"],
        ],
        [30, 24, 136],
    )
    pdf.body('Display format: "label: state" when label is set; otherwise state only.')

    pdf.subsection_title("4.6 progress_ring")
    pdf.table(
        ["Field", "Type", "Default", "Description"],
        [
            ["value", "binding", "-", "Numeric value for arc sweep"],
            ["min", "integer", "0", "Minimum value (must be < max)"],
            ["max", "integer", "100", "Maximum value"],
        ],
        [28, 24, 22, 116],
    )
    pdf.body(
        "Rendering: Tile - circular Arc (dynamic on API 34+). App - CircularProgressIndicator."
    )

    pdf.subsection_title("4.7 row / column / box")
    pdf.table(
        ["Type", "Field", "Description"],
        [
            ["row", "children[]", "Horizontal layout, 4dp spacing between children"],
            ["column", "children[]", "Vertical layout, 4dp spacing between children"],
            ["box", "children[]", "Overlay children (e.g. ring + centered text)"],
        ],
        [28, 28, 134],
    )
    pdf.body("Max 6 children per container. Children beyond the limit are truncated.")

    pdf.subsection_title("4.8 conditional")
    pdf.table(
        ["Field", "Type", "Description"],
        [
            ["condition", "binding", "Evaluated for truthiness"],
            ["then", "component", "Rendered when condition is truthy"],
            ["else", "component?", "Rendered when condition is falsy (JSON key: else)"],
        ],
        [30, 24, 136],
    )

    pdf.add_page()
    pdf.section_title("5. Bindings (Data Resolution)")
    pdf.body(
        "Bindings describe how values are resolved from Home Assistant. There is no separate "
        "formatting type - use Jinja templates for formatted text."
    )
    pdf.table(
        ["type", "JSON fields", "Description"],
        [
            ["constant", "value: any JSON", "Fixed value (string, number, boolean, etc.)"],
            ["entity_state", "entityId, attribute?", "Entity state or attribute value"],
            ["template", "template: string", "Home Assistant Jinja2 template"],
        ],
        [28, 42, 120],
    )
    pdf.subsection_title("5.1 Entity ID Format")
    pdf.body("Pattern: ^[a-z][a-z0-9_]*\\.[a-z0-9_]+$  (e.g. light.living_room, sensor.car_battery)")

    pdf.subsection_title("5.2 Formatting Examples")
    pdf.code_block(
        '{ "type": "template", "template": "{{ states(\'sensor.temp\') }} degreesF" }\n'
        '{ "type": "template", "template": "{{ states(\'sensor.battery\') }}%" }\n'
        '{ "type": "constant", "value": "Home" }\n'
        '{ "type": "constant", "value": "mdi:lightbulb" }\n'
        '{ "type": "entity_state", "entityId": "binary_sensor.motion" }\n'
        '{ "type": "entity_state", "entityId": "sensor.temp", "attribute": "unit_of_measurement" }'
    )

    pdf.subsection_title("5.3 State Cache Keys")
    pdf.bullet("entity:{entityId} - entity state")
    pdf.bullet("entity:{entityId}:attr:{attribute} - entity attribute")
    pdf.bullet("template:{template} - template result")
    pdf.bullet("constant - resolved inline, not cached")

    pdf.section_title("6. Actions")
    pdf.table(
        ["type", "Fields", "Behavior"],
        [
            ["toggle_entity", "entityId", "Toggle entity via integration (lights, switches, etc.)"],
            ["call_service", "domain, service, data?, requiresConfirmation?",
             "Call HA service with optional service data map"],
            ["navigate", "dashboardId, pageId", "Open full dashboard at page (deep link)"],
            ["refresh", "(none)", "Request tile/dashboard refresh"],
            ["open_full_dashboard", "dashboardId, pageId?", "Open Compose dashboard activity"],
        ],
        [32, 48, 110],
    )

    pdf.subsection_title("6.1 Sensitive Actions & Confirmation")
    pdf.body("On tiles, sensitive actions are skipped (not executed) - no confirmation UI on tiles yet.")
    pdf.bullet("call_service requires confirmation when requiresConfirmation=true")
    pdf.bullet("Or domain is lock, cover, or alarm_control_panel")
    pdf.bullet("Or service is lock, unlock, open_cover, close_cover, arm_away, disarm")
    pdf.bullet("toggle_entity requires confirmation when entity domain is lock, cover, or alarm_control_panel")
    pdf.body("In the full Compose app, actions execute directly without confirmation checks.")

    pdf.subsection_title("6.2 Deep Links")
    pdf.body("homeassistant://wear-dashboard/{dashboardId}[/{pageId}]")

    pdf.section_title("7. Refresh Policies")
    pdf.table(
        ["type", "Fields", "Tile behavior"],
        [
            ["on_enter", "-", "Default; tile freshness interval ~60 seconds"],
            ["on_entity_change", "-", "WebSocket entity updates; tile freshness ~60s"],
            ["interval", "seconds (>= 1)", "Tile freshness = seconds × 1000 ms"],
            ["manual", "-", "Tile freshness = 0 (no auto stale window)"],
        ],
        [36, 36, 118],
    )
    pdf.body('Example: { "type": "interval", "seconds": 30 }')

    pdf.add_page()
    pdf.section_title("8. Visibility & Truthiness")
    pdf.subsection_title("8.1 Visibility (visible binding)")
    pdf.body("Component hidden when resolved value is any of (case-insensitive):")
    pdf.body("false, off, no, hidden, none, 0, or empty string. Null/missing visible = shown.")

    pdf.subsection_title("8.2 Conditional truthiness")
    pdf.body("Condition is falsy when value is (case-insensitive):")
    pdf.body("false, off, no, unknown, unavailable, none, null, 0, 0.0, or empty string.")

    pdf.section_title("9. Validation Rules")
    pdf.table(
        ["Rule", "Limit / Pattern"],
        [
            ["Max component tree depth", "5 levels (root = depth 1)"],
            ["Max children per container", "6 (row, column, box)"],
            ["Min refresh interval", "1 second"],
            ["Entity id pattern", "^[a-z][a-z0-9_]*\\.[a-z0-9_]+$"],
            ["Service domain/service", "^[a-z][a-z0-9_]*$"],
            ["Pages", "At least 1; unique non-blank ids"],
            ["Surface page refs", "Must reference existing page id"],
            ["Button", "Must have text and/or icon"],
            ["Progress ring", "min must be less than max"],
        ],
        [70, 120],
    )
    pdf.body("Validation entry point: validate(config) returns ValidationResult with path/message errors.")

    pdf.section_title("10. Device Capabilities & Layout Limits")
    pdf.table(
        ["Capability", "Value / Rule"],
        [
            ["Screen shapes", "Round, Square"],
            ["Size buckets", "Small (<=180dp), Medium (<=224dp), Large (>224dp)"],
            ["Round reference", "min(widthDp, heightDp)"],
            ["Square reference", "widthDp"],
            ["Max tree depth", "5"],
            ["Max children per container", "6"],
            ["Dynamic expressions", "API 34+ (Android 14); max 4 per render"],
            ["Scrollable layouts", "Supported in Compose app"],
            ["Ongoing Activity", "API 30+ (Android 11)"],
        ],
        [70, 120],
    )
    pdf.body(
        "At render time, components beyond max depth are skipped; excess children are truncated."
    )

    pdf.section_title("11. Rendering Surfaces")
    pdf.table(
        ["Surface", "Renderer", "Notes"],
        [
            ["Tile", "ProtoLayoutWearDashboardRenderer", "Wear OS tile; 4dp spacing; refresh button overlay"],
            ["Full app", "ComposeWearDashboardRenderer", "Scrollable; Material 3 Expressive"],
            ["Widget", "Not enabled", "WEAR_WIDGETS_ENABLED = false (future)"],
        ],
        [28, 62, 100],
    )

    pdf.subsection_title("11.1 Dynamic Expressions (Tiles Only)")
    pdf.bullet("Only progress_ring uses ProtoLayout dynamic float props")
    pdf.bullet("Requires API 34+ and budget of max 4 expressions per tile render")
    pdf.bullet("Values computed at render time from cached HA state; updated on next tile refresh")
    pdf.bullet("Falls back to static arc when budget exhausted or unsupported")

    pdf.section_title("12. Starter Templates")
    pdf.body("Bundled in common/src/main/assets/wear_dashboard_templates/. Phone wizard replaces placeholder entity IDs.")
    pdf.table(
        ["Template ID", "Title", "Entity slots"],
        [
            ["home", "Home", "temperature, occupancy, living_room"],
            ["car", "Car", "battery, lock, climate"],
            ["energy", "Energy", "solar, grid, battery"],
            ["security", "Security", "alarm, front_door, motion"],
        ],
        [32, 28, 130],
    )
    pdf.body("All templates use surfaces.tile.page and surfaces.app.startPage = compact.")

    pdf.add_page()
    pdf.section_title("13. Complete Example")
    pdf.code_block(
        '{\n'
        '  "version": 1,\n'
        '  "id": "home",\n'
        '  "title": "Home",\n'
        '  "refreshPolicy": { "type": "on_entity_change" },\n'
        '  "surfaces": {\n'
        '    "tile": { "page": "compact" },\n'
        '    "app": { "startPage": "compact" }\n'
        '  },\n'
        '  "pages": [{\n'
        '    "id": "compact",\n'
        '    "title": "Home",\n'
        '    "root": {\n'
        '      "type": "column",\n'
        '      "id": "root",\n'
        '      "children": [\n'
        '        {\n'
        '          "type": "text",\n'
        '          "id": "temperature",\n'
        '          "text": {\n'
        '            "type": "template",\n'
        '            "template": "{{ states(\'sensor.temperature\') }} degrees"\n'
        '          }\n'
        '        },\n'
        '        {\n'
        '          "type": "status_chip",\n'
        '          "id": "occupancy",\n'
        '          "state": { "type": "entity_state", "entityId": "binary_sensor.occupancy" },\n'
        '          "label": { "type": "constant", "value": "Home" }\n'
        '        },\n'
        '        {\n'
        '          "type": "button",\n'
        '          "id": "living_room",\n'
        '          "text": { "type": "constant", "value": "Living room" },\n'
        '          "icon": { "type": "constant", "value": "mdi:lightbulb" },\n'
        '          "tapAction": { "type": "toggle_entity", "entityId": "light.living_room" }\n'
        '        }\n'
        '      ]\n'
        '    }\n'
        '  }]\n'
        '}'
    )

    pdf.section_title("14. Car Dashboard Example (progress_ring + box)")
    pdf.code_block(
        '{\n'
        '  "type": "box",\n'
        '  "id": "root",\n'
        '  "children": [\n'
        '    {\n'
        '      "type": "progress_ring",\n'
        '      "id": "battery_ring",\n'
        '      "value": { "type": "entity_state", "entityId": "sensor.car_battery" },\n'
        '      "min": 0, "max": 100\n'
        '    },\n'
        '    {\n'
        '      "type": "text",\n'
        '      "id": "battery_text",\n'
        '      "text": { "type": "template", "template": "{{ states(\'sensor.car_battery\') }}%" }\n'
        '    },\n'
        '    {\n'
        '      "type": "row",\n'
        '      "id": "actions",\n'
        '      "children": [\n'
        '        {\n'
        '          "type": "button",\n'
        '          "id": "lock",\n'
        '          "icon": { "type": "constant", "value": "mdi:lock" },\n'
        '          "tapAction": {\n'
        '            "type": "call_service",\n'
        '            "domain": "button", "service": "press",\n'
        '            "data": { "entity_id": "button.car_lock" }\n'
        '          }\n'
        '        }\n'
        '      ]\n'
        '    }\n'
        '  ]\n'
        '}'
    )

    pdf.section_title("15. Quick Reference Cheat Sheet")
    pdf.table(
        ["Category", "Values"],
        [
            ["Binding types", "constant | entity_state | template"],
            ["Component types", "text | icon | button | status_chip | progress_ring | row | column | box | conditional"],
            ["Action types", "toggle_entity | call_service | navigate | refresh | open_full_dashboard"],
            ["Refresh types", "on_enter | on_entity_change | interval | manual"],
            ["Icon format", "mdi:icon_name (Material Design Icons)"],
        ],
        [40, 150],
    )

    pdf.section_title("16. Source Files (Repository)")
    pdf.bullet("Models: common/.../wear/dashboard/model/")
    pdf.bullet("Validation: common/.../wear/dashboard/validation/WearDashboardValidation.kt")
    pdf.bullet("JSON config: common/.../wear/dashboard/model/WearDashboardJson.kt")
    pdf.bullet("Templates: common/src/main/assets/wear_dashboard_templates/")
    pdf.bullet("Tile renderer: wear/.../tiles/dashboard/ProtoLayoutWearDashboardRenderer.kt")
    pdf.bullet("App renderer: wear/.../home/views/dashboard/ComposeWearDashboardRenderer.kt")

    pdf.ln(4)
    pdf.set_font("Helvetica", "I", 9)
    pdf.set_text_color(100, 100, 100)
    pdf.multi_cell(
        pdf.effective_width(),
        5,
        "Generated from Home Assistant Companion for Android (Wear Dashboard MVP). "
        "Schema version 1 as of 2026.",
    )

    pdf.output(output_path)


if __name__ == "__main__":
    build_pdf("/home/cory/repos/android/docs/wear-dashboard/Wear-Dashboard-Schema-Reference.pdf")
    print("Wrote docs/wear-dashboard/Wear-Dashboard-Schema-Reference.pdf")
