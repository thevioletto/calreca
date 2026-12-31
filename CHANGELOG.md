# Changelog

All notable changes to Calreca are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [1.2.0] - 2026-12-31

### Added
- Yearly Stats view with totals, averages, and day-by-day bag breakdown
- Navigation bar style setting (fixed bottom bar by default, with optional expressive floating bar)
- Automatic current-date labels when creating new days (for example, `31 Dec`)
- Confirmation, progress, and before/after total dialogs for all Year Rules changes, including re-sorting bags when changing the separator weight

### Changed
- Renamed the Years tab to Ledgers and removed the redundant Duplicate button
- Pinned headers and consistent spacing across all screens

### Fixed
- Bottom padding on 3-button navigation devices
- Dismissible snackbars with a close button

## [1.1.0] - 2026-12-31

### Added
- Back up and restore all years or export an individual year as JSON from Settings
- Automatic full and half bag sorting when pasting multiple weights
- Configurable half/full bag weight separator and maximum full bag weight per year
- Year stepper and scrollable year picker when creating a new harvest year

### Changed
- Improved Settings organization with an app info card and version display

## [1.0.0] - 2026-12-30

### Added
- Setup flow to enter harvest year, rate per quintal, and empty bag weights before starting Day 1
- Daily weighing with full and half bags under each day
- Automatic net weight and total calculations
- Separate yearly ledgers saved offline on your device
- Material 3 Expressive design
