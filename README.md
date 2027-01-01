# RAMSAR CITY

RAMSAR CITY Android project - version 6.2

Changes in this delivery:
- ShareIt sends a ZIP package containing property JSON and attached photos. The receiver imports new records while preserving existing records.
- Property writes use synchronous SharedPreferences commits and surface save failures.
- Settings (three-dot menu) support light/dark mode, gold/blue/green accent colors, 2/3/4-column layout, and editable category names/order/icons.
- Renaming a category migrates existing property type values where the old category is no longer present.

Open the project root in Android Studio and build the required owner or user product flavor.

Version 6.2 transfer hardening:
- ShareIt ZIP packages include the sender category list in categories.json.
- Receiver maps renamed categories to its own category names (including the land/old-building category), so imported listings appear in the matching destination category.
- Missing destination categories are created when possible rather than leaving records hidden from the category grid.
- Photo packaging/import now fails visibly if a referenced image cannot be read or restored; incomplete packages are not silently accepted.
- Duplicate records are checked before image restoration to avoid orphaned image files.