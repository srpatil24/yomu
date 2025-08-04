# Yomu - Complete App Documentation & Android Development Learning Guide

## Recent Improvements

### JSON Extension System Enhancements
1. **Separate Selectors for Different Page Types**: Added optional `popular` and `latest` selectors that allow different CSS selectors for search, popular, and latest novel pages since these often have different HTML structures
2. **Optional Popular/Latest Novels**: Made popular and latest novel functionality completely optional - extensions can now be search-only if the source doesn't support popular/latest browsing
3. **Enhanced Chapter List Pagination**: Improved pagination support for separate chapter list pages with better URL construction and parameter handling
4. **Flexible URL Templates**: Enhanced support for `{id}`, `{novel_url}`, and `{page}` parameters in chapter list URLs
5. **Reverse Chapter Order Support**: Added `reverse_chapter_order` setting for sources that list newest chapters first
6. **Separate Chapter List Pages**: Added `separate_chapter_list_page` setting for sources with dedicated chapter listing pages
7. **Chapter Date Display**: Enhanced UI to show publication dates beneath chapter titles when available
8. **Improved Chapter Navigation**: Better visual hierarchy with chapter names on left, download buttons on right, and dates below
9. **Expand Button Support**: Added `chapter_list_expand_button` selector for sources that require clicking "Show More" to reveal all chapters
10. **Memory Optimization**: Implemented comprehensive memory management to prevent OutOfMemoryError crashes with large chapter lists (2000+ chapters)
11. **AJAX Search Support**: Added comprehensive support for sources where search functionality uses JavaScript/AJAX instead of URL navigation, with configurable selectors, timing, and interaction patterns

### Key Benefits of New Format:
- **More Flexible**: Different page types can have completely different HTML structures
- **Better Customization**: Optional components allow extensions to be tailored to specific site capabilities
- **Improved Pagination**: Better support for complex pagination scenarios
- **AJAX Compatibility**: Full support for modern JavaScript-based search interfaces
- **Enhanced Performance**: Memory optimizations for large datasets
- **Easier Maintenance**: Clear separation of concerns between different page types

### Repository System Improvements
1. **GitLab Support**: Added support for GitLab repositories alongside GitHub
2. **Universal Repository Handler**: Automatic detection of repository type (GitHub/GitLab)
3. **Enhanced Error Handling**: Better error reporting for repository import failures

### UI/UX Improvements
1. **Enhanced Chapter List**: Publication dates displayed in smaller text below chapter titles
2. **Better Visual Hierarchy**: Clear separation between chapter title, date, and download button
3. **Improved Accessibility**: Better contrast and spacing for read/unread chapter indicators

---

## Table of Contents
1. [App Overview](#app-overview)
2. [Current App Architecture & Features](#current-app-architecture--features)
3. [Extension JSON Format Documentation](#extension-json-format-documentation)
4. [Android Development Learning Path](#android-development-learning-path)
5. [Technologies Used in Yomu](#technologies-used-in-yomu)
6. [Key Components Deep Dive](#key-components-deep-dive)

---

## App Overview

**Yomu** is a sophisticated Android e-book reader application specifically designed for reading web novels. It follows modern Android architecture patterns and provides a comprehensive reading experience with features like offline reading, text-to-speech, custom theming, and extensible source management.

### Core Purpose
- **Primary Function**: Read web novels from various online sources
- **Target Content**: Light novels, web novels, fan translations
- **Key Differentiator**: Extensible source system using JSON configurations

---

## Current App Architecture & Features

### Navigation Structure
The app uses **Bottom Navigation** with 5 main tabs:

#### 1. **Library Tab** (`LibraryFragment`)
- **Purpose**: Central hub for managing your novel collection
- **Features**:
  - Display all bookmarked/downloaded novels
  - Multiple view modes: Grid, List, Compact, Cover-only
  - Sorting options: Alphabetical, Date Added, Last Read, Total Chapters, Unread Count
  - Filtering: Show/hide downloaded, started, unread novels
  - Search within library
  - Bulk operations via bottom sheet options
- **Key Components**:
  - `LibraryViewModel`: Manages library state and operations
  - `LibraryAdapter`: RecyclerView adapter with multiple view types
  - Library bottom sheets for filtering/sorting options

#### 2. **Updates Tab** (`UpdatesFragment`)
- **Purpose**: Track new chapters for followed novels
- **Features**:
  - Shows recently updated novels from your library
  - Groups updates by date
  - Quick access to new chapters
  - Mark chapters as read
- **Background Process**: `NovelUpdateWorker` checks for updates periodically

#### 3. **History Tab** (`HistoryFragment`)
- **Purpose**: View reading history and recently accessed novels
- **Features**:
  - Shows recently read novels and chapters
  - Resume reading from where you left off
  - Clear history option
- **Privacy**: Respects incognito mode setting

#### 4. **Sources Tab** (`SourcesFragment`)
- **Purpose**: Browse and manage novel sources/extensions
- **Features**:
  - View all installed extensions
  - Enable/disable sources
  - Pin frequently used sources
  - Search novels from specific sources
  - Install new extensions from repositories

#### 5. **Settings Tab** (`SettingsFragment`)
- **Purpose**: App configuration and preferences
- **Features**:
  - **Mode Settings**:
    - Offline mode (uses only downloaded content)
    - Incognito mode (pauses history tracking)
  - **Appearance Settings**: Theme, font, reading preferences
  - **Download Settings**: WiFi-only, auto-download new chapters
  - **Backup/Restore**: Export/import app data
  - **Categories Management**: Organize novels into custom categories
  - **Repository Management**: Add/remove extension repositories

### Core Features Deep Dive

#### Reading Experience (`ReaderActivity`)
- **Text Display**: Web-based reader using WebView for rich formatting
- **Navigation**: Chapter-by-chapter navigation with swipe gestures
- **Chapter List UI**: 
  - Chapter name displayed prominently on the left
  - Download button positioned on the right
  - Publication date shown below chapter name in smaller text (when available)
  - Read/unread status with visual dimming for completed chapters
- **Reading Modes**:
  - Day/Night themes with customizable colors
  - Font size and family adjustment
  - Line spacing and margin controls
  - Screen orientation lock
  - Immersive/fullscreen mode
- **Text-to-Speech Integration**:
  - Sentence-by-sentence playback
  - Speed and pitch controls
  - Progress persistence across app restarts
  - Auto-advance to next chapter

#### Download System
- **Background Downloads**: `DownloadWorker` and `ChapterDownloadWorker`
- **Queue Management**: `DownloadQueueActivity` for managing active downloads
- **Settings**: 
  - WiFi-only downloads
  - Auto-download new chapters for library novels
  - Download location management
- **Offline Reading**: Complete offline capability when downloaded

#### Extension System
**Architecture**: Plugin-based system supporting JSON-configured extensions
- **Extension Manager**: `ExtensionManager` handles loading/installing extensions
- **Source Interface**: `ExtensionSource` defines contract for all sources
- **JSON Extensions**: `JsonExtensionSource` implements sources via JSON config
- **Repository System**: GitHub and GitLab-based extension repositories via `UniversalRepoImporter`
- **Advanced Features**:
  - Reverse chapter order support for sources that list newest chapters first
  - Separate chapter list page support for complex site structures
  - Chapter date extraction and display
  - Improved chapter navigation with publication dates

#### Data Persistence
**Database**: Room database with entities:
- `Novel`: Book metadata (title, author, cover, progress, etc.)
- `Chapter`: Individual chapter data (content, download status, read status)
- `Extension`: Installed extension metadata
- `TrackedRepo`: Repository URLs for extension updates
- `DownloadTask`: Active download queue items
- `ReadingHistory`: User reading history tracking

#### App Modes
- **Offline Mode**: Restricts network access, uses only downloaded content
- **Incognito Mode**: Disables history tracking and progress saving
- **Normal Mode**: Full functionality with network access and tracking

---

## Extension JSON Format Documentation

### Overview
Yomu uses JSON configuration files to define novel sources. These configurations specify how to scrape websites for novel data, chapters, and content.

### Complete JSON Structure

```json
{
  "id": "example_source",
  "name": "Example Novel Site",
  "base_url": "https://example-novels.com",
  "lang": "en",
  "version": "1.0",
  "author": "Developer Name",
  "description": "Extension for Example Novel Site",
  "icon_url": "https://example-novels.com/favicon.ico",
  
  "selectors": {
    "search": {
      "novel_list": "div.search-results .novel-item",
      "novel_title": "h3.title a",
      "novel_author": ".author-name",
      "novel_cover": "img.cover",
      "novel_url": "h3.title a",
      "next_page": ".pagination .next"
    },
    "popular": {
      "novel_list": "div.popular-novels .novel-card",
      "novel_title": "h2.card-title a",
      "novel_author": ".card-author",
      "novel_cover": "img.card-cover",
      "novel_url": "h2.card-title a",
      "next_page": ".pagination .next"
    },
    "latest": {
      "novel_list": "div.latest-novels .novel-row",
      "novel_title": "h4.row-title a",
      "novel_author": ".row-author",
      "novel_cover": "img.row-cover",
      "novel_url": "h4.row-title a",
      "next_page": ".pagination .next"
    },
    "novel": {
      "title": "h1.novel-title",
      "author": ".novel-author",
      "description": ".novel-description",
      "cover": ".novel-cover img",
      "status": ".novel-status",
      "genres": ".novel-genres .genre",
      "chapter_list": ".chapter-list .chapter-item",
      "chapter_title": ".chapter-title",
      "chapter_url": ".chapter-title a",
      "chapter_date": ".chapter-date",
      "chapter_list_next_page": ".pagination .next",
      "chapter_list_expand_button": "#show-more-chapters span"
    },
    "chapter": {
      "content": ".chapter-content",
      "title": ".chapter-title",
      "next_chapter": ".nav-next a",
      "prev_chapter": ".nav-prev a"
    }
  },
  
  "urls": {
    "search": "/search?q={query}&page={page}",
    "popular": "/popular?page={page}",
    "latest": "/latest?page={page}",
    "novel_detail": "/novel/{id}",
    "chapter_list": "/novel/{id}/chapters?page={page}"
  },
  
  "settings": {
    "delay_between_requests": 3000,
    "max_concurrent_requests": 1,
    "use_cloudflare_bypass": false,
    "custom_headers": {
      "User-Agent": "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/112.0.0.0 Mobile Safari/537.36"
    },
    "requires_login": false,
    "search_delay": 1000,
    "reverse_chapter_order": false,
    "separate_chapter_list_page": false,
    "ajax_search": {
      "search_page_url": "https://example-novels.com/search",
      "search_input_selector": "#search-input",
      "search_button_selector": "#search-button",
      "wait_for_results_selector": ".search-results .novel-item",
      "results_container_selector": ".search-results",
      "no_results_selector": ".no-results",
      "loading_selector": ".loading",
      "max_wait_time": 10000,
      "additional_wait_time": 2000,
      "pre_search_script": "console.log('Starting search...');",
      "post_search_script": "console.log('Search triggered');",
      "search_trigger_events": ["click"],
      "clear_input_before_search": true,
      "simulate_typing": false,
      "typing_delay": 100
    }
  }
}
```

### Field Descriptions

#### Top-Level Fields
- **`id`** (required): Unique identifier for the extension
- **`name`** (required): Display name shown in the app
- **`base_url`** (required): Root URL of the novel website
- **`lang`**: Language code (e.g., "en", "ja", "zh")
- **`version`**: Extension version for update tracking
- **`author`**: Extension developer name
- **`description`**: Brief description of the source
- **`icon_url`**: URL to source icon/logo

#### Selectors Object
**Purpose**: CSS/XPath selectors for extracting data from web pages

##### Search Selectors (`selectors.search`)
- **`novel_list`**: Container for search result items
- **`novel_title`**: Novel title selector within each result
- **`novel_author`**: Author name selector (optional)
- **`novel_cover`**: Cover image selector (optional)
- **`novel_url`**: Link to novel detail page
- **`next_page`**: Next page button for pagination (optional)

##### Popular Selectors (`selectors.popular`) - **OPTIONAL**
- **`novel_list`**: Container for popular novel items
- **`novel_title`**: Novel title selector within each popular result
- **`novel_author`**: Author name selector (optional)
- **`novel_cover`**: Cover image selector (optional)
- **`novel_url`**: Link to novel detail page
- **`next_page`**: Next page button for pagination (optional)

##### Latest Selectors (`selectors.latest`) - **OPTIONAL**
- **`novel_list`**: Container for latest novel items
- **`novel_title`**: Novel title selector within each latest result
- **`novel_author`**: Author name selector (optional)
- **`novel_cover`**: Cover image selector (optional)
- **`novel_url`**: Link to novel detail page
- **`next_page`**: Next page button for pagination (optional)

##### Novel Detail Selectors (`selectors.novel`)
- **`title`**: Main novel title on detail page
- **`author`**: Author name on detail page (optional)
- **`description`**: Novel synopsis/description (optional)
- **`cover`**: Main cover image (optional)
- **`status`**: Publication status (ongoing/completed) (optional)
- **`genres`**: Genre tags (optional)
- **`chapter_list`**: Container for chapter list items
- **`chapter_title`**: Chapter title within each list item
- **`chapter_url`**: Link to individual chapter
- **`chapter_date`**: Chapter publication date (optional)
- **`chapter_list_next_page`**: Next page for chapter list pagination (optional)
- **`chapter_list_expand_button`**: Selector for "Show More" or "Read More" button to expand chapter list (optional)

##### Chapter Content Selectors (`selectors.chapter`)
- **`content`**: Main chapter text content
- **`title`**: Chapter title on chapter page (optional)
- **`next_chapter`**: Link to next chapter (optional)
- **`prev_chapter`**: Link to previous chapter (optional)

#### URLs Object
**Purpose**: URL templates for different operations

- **`search`**: Search URL template (`{query}` = search term, `{page}` = page number)
- **`popular`**: Popular novels URL template (optional - only include if site has popular novels)
- **`latest`**: Latest novels URL template (optional - only include if site has latest novels)
- **`novel_detail`**: Novel detail page template (optional)
- **`chapter_list`**: Chapter list URL template for separate chapter list pages (optional)
  - Use `{id}` for novel ID extracted from URL
  - Use `{novel_url}` for full novel URL
  - Use `{page}` for pagination support

#### Settings Object
**Purpose**: Extension-specific configuration

- **`delay_between_requests`**: Milliseconds to wait between requests (default: 3000)
- **`max_concurrent_requests`**: Maximum simultaneous requests (default: 1)
- **`use_cloudflare_bypass`**: Enable Cloudflare protection bypass (default: false)
- **`custom_headers`**: Additional HTTP headers
- **`requires_login`**: Whether source requires authentication (default: false)
- **`search_delay`**: Additional delay for search requests (default: 1000)
- **`reverse_chapter_order`**: Reverse the order of chapters if source lists them backwards (default: false)
- **`separate_chapter_list_page`**: Use a separate page for chapter list instead of novel detail page (default: false)
- **`ajax_search`**: Configuration for AJAX-based search functionality (optional)

#### AJAX Search Configuration (`ajax_search`)
**Purpose**: For sources where search is performed via JavaScript on the current page instead of navigating to a new URL

- **`search_page_url`**: The base URL of the search page
- **`search_input_selector`**: CSS selector for the search input field
- **`search_button_selector`**: CSS selector for the search button
- **`wait_for_results_selector`**: CSS selector to wait for before extracting results
- **`results_container_selector`**: Container to check for results (optional)
- **`no_results_selector`**: Selector indicating no results found (optional)
- **`loading_selector`**: Selector for loading indicator (optional)
- **`max_wait_time`**: Maximum time to wait for results in milliseconds (default: 10000)
- **`additional_wait_time`**: Additional time to wait after results appear in milliseconds (default: 2000)
- **`pre_search_script`**: JavaScript to execute before search (optional)
- **`post_search_script`**: JavaScript to execute after search (optional)
- **`search_trigger_events`**: Events to trigger on search button (default: ["click"])
- **`clear_input_before_search`**: Whether to clear input field before typing (default: true)
- **`simulate_typing`**: Whether to simulate typing instead of setting value directly (default: false)
- **`typing_delay`**: Delay between keystrokes when simulating typing in milliseconds (default: 100)

### Example Minimal Configuration

```json
{
  "id": "simple_source",
  "name": "Simple Novel Site",
  "base_url": "https://simple-novels.com",
  
  "selectors": {
    "search": {
      "novel_list": ".novel-item",
      "novel_title": ".title",
      "novel_url": ".title a"
    },
    "novel": {
      "title": "h1",
      "chapter_list": ".chapter",
      "chapter_title": ".chapter-title",
      "chapter_url": ".chapter-title a"
    },
    "chapter": {
      "content": ".content"
    }
  },
  
  "urls": {
    "search": "/search?q={query}"
  }
}
```

### Advanced Configuration Examples

#### Different Selectors for Different Page Types
```json
{
  "selectors": {
    "search": {
      "novel_list": ".search-results .novel-item",
      "novel_title": ".search-title a",
      "novel_author": ".search-author",
      "novel_cover": ".search-cover img",
      "novel_url": ".search-title a"
    },
    "popular": {
      "novel_list": ".popular-grid .novel-card",
      "novel_title": ".card-title a",
      "novel_author": ".card-author",
      "novel_cover": ".card-image img",
      "novel_url": ".card-title a"
    },
    "latest": {
      "novel_list": ".latest-list .novel-row",
      "novel_title": ".row-title a",
      "novel_author": ".row-author",
      "novel_cover": ".row-thumbnail img",
      "novel_url": ".row-title a"
    }
  }
}
```

#### Optional Popular Novels (Search-Only Extension)
```json
{
  "selectors": {
    "search": {
      "novel_list": ".search-results .item",
      "novel_title": ".title",
      "novel_url": ".title a"
    }
  },
  "urls": {
    "search": "/search?q={query}&page={page}"
  }
}
```

#### Separate Chapter List with Pagination
```json
{
  "urls": {
    "chapter_list": "/book/{id}/chapters?page={page}"
  },
  "selectors": {
    "novel": {
      "chapter_list": ".chapter-list .chapter-item",
      "chapter_title": ".chapter-name a",
      "chapter_url": ".chapter-name a",
      "chapter_date": ".chapter-date",
      "chapter_list_next_page": ".pagination .next-page"
    }
  },
  "settings": {
    "separate_chapter_list_page": true
  }
}
```

#### Reverse Chapter Order (for sources that list newest first)
```json
{
  "settings": {
    "reverse_chapter_order": true
  }
}
```

#### Expand Button Support (for sources with "Show More" functionality)
```json
{
  "selectors": {
    "novel": {
      "chapter_list_expand_button": "#show-more-chapters span"
    }
  }
}
```

#### Chapter Date Support
```json
{
  "selectors": {
    "novel": {
      "chapter_date": ".chapter-date"
    }
  }
}
```

#### AJAX Search Configuration
For sources where search is performed via JavaScript on the current page instead of navigating to a new URL:

```json
{
  "settings": {
    "ajax_search": {
      "search_page_url": "https://example-novels.com/search",
      "search_input_selector": "#search-input",
      "search_button_selector": "#search-button",
      "wait_for_results_selector": ".search-results .novel-item",
      "results_container_selector": ".search-results",
      "max_wait_time": 10000,
      "additional_wait_time": 2000
    }
  }
}
```

#### Advanced AJAX Search with Custom Scripts
For complex search interactions that require custom JavaScript:

```json
{
  "settings": {
    "ajax_search": {
      "search_page_url": "https://complex-novels.com/search",
      "search_input_selector": "input[name='query']",
      "search_button_selector": "button[type='submit']",
      "wait_for_results_selector": ".results-container .book-item",
      "no_results_selector": ".no-results-message",
      "loading_selector": ".loading-spinner",
      "max_wait_time": 15000,
      "additional_wait_time": 3000,
      "pre_search_script": "document.querySelector('.search-filter-dropdown').value = 'title';",
      "post_search_script": "console.log('Search request sent');",
      "search_trigger_events": ["click", "submit"],
      "clear_input_before_search": true,
      "simulate_typing": true,
      "typing_delay": 150
    }
  }
}
```

#### AJAX Search with Typing Simulation
For sources that require realistic typing behavior:

```json
{
  "settings": {
    "ajax_search": {
      "search_page_url": "https://realistic-novels.com/search",
      "search_input_selector": "#searchBox",
      "search_button_selector": ".search-btn",
      "wait_for_results_selector": ".search-results .novel-card",
      "simulate_typing": true,
      "typing_delay": 100,
      "max_wait_time": 12000
    }
  }
}
```

### Enhanced NovelFire Example (Updated Format)
```json
{
  "id": "novelfire",
  "name": "NovelFire",
  "base_url": "https://novelfire.net",
  "lang": "en",
  "version": "2.0",
  "author": "Yomu Team",
  "description": "Popular web novel reading platform with separate chapter lists and different page layouts",
  
  "selectors": {
    "search": {
      "novel_list": ".novel-item",
      "novel_title": ".novel-title",
      "novel_author": ".novel-author",
      "novel_cover": ".novel-cover img",
      "novel_url": ".novel-item a",
      "next_page": "li.page-item:nth-child(14) > a:nth-child(1)"
    },
    "popular": {
      "novel_list": ".ranking-item",
      "novel_title": ".ranking-title",
      "novel_author": ".ranking-author",
      "novel_cover": ".ranking-cover img",
      "novel_url": ".ranking-item a",
      "next_page": ".pagination .next"
    },
    "latest": {
      "novel_list": ".latest-item",
      "novel_title": ".latest-title",
      "novel_author": ".latest-author",
      "novel_cover": ".latest-cover img",
      "novel_url": ".latest-item a",
      "next_page": ".pagination .next"
    },
    "novel": {
      "title": "h1, .book-title",
      "author": ".book-author",
      "description": ".book-description, .summary",
      "cover": ".book-cover img",
      "status": ".book-status",
      "genres": ".book-genres .genre, .genres a",
      "chapter_list": ".chapter-list .chapter-item",
      "chapter_title": "a",
      "chapter_url": "a",
      "chapter_date": ".chapter-date",
      "chapter_list_next_page": ".pagination .next"
    },
    "chapter": {
      "content": "#content p",
      "title": "#content h3",
      "next_chapter": ".next-chapter a",
      "prev_chapter": ".prev-chapter a"
    }
  },
  
  "urls": {
    "search": "/search?keyword={query}&page={page}",
    "popular": "/ranking?page={page}",
    "latest": "/latest?page={page}",
    "novel_detail": "{novel_url}",
    "chapter_list": "{novel_url}/chapters?page={page}"
  },
  
  "settings": {
    "delay_between_requests": 3000,
    "max_concurrent_requests": 1,
    "use_cloudflare_bypass": false,
    "custom_headers": {
      "User-Agent": "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/112.0.0.0 Mobile Safari/537.36"
    },
    "requires_login": false,
    "reverse_chapter_order": true,
    "separate_chapter_list_page": true,
    "search_delay": 1500
  }
}
```
### NovelBuddy Example (Updated Format)
```json
{
  "id": "novelbuddy",
  "name": "NovelBuddy",
  "base_url": "https://novelbuddy.io",
  "lang": "en",
  "version": "2.0",
  "author": "Yomu Team",
  "description": "Modern web novel reading platform with expand button support",
  
  "selectors": {
    "search": {
      "novel_list": ".book-item",
      "novel_title": "h3 a",
      "novel_author": ".novel-author",
      "novel_cover": "a img",
      "novel_url": "h3 a"
    },
    "popular": {
      "novel_list": ".top-book-item",
      "novel_title": ".top-title a",
      "novel_author": ".top-author",
      "novel_cover": ".top-cover img",
      "novel_url": ".top-title a"
    },
    "novel": {
      "title": "div.name.box h1",
      "author": "div.meta:nth-child(2) > p:nth-child(1) > a:nth-child(2) > span:nth-child(1)",
      "description": "p.content",
      "cover": ".img-cover img",
      "status": "div.meta:nth-child(2) > p:nth-child(2) > a:nth-child(2) > span:nth-child(1)",
      "chapter_list": ".chapter-list li",
      "chapter_title": "a",
      "chapter_url": "a",
      "chapter_list_expand_button": "#show-more-chapters"
    },
    "chapter": {
      "content": ".content-inner",
      "title": "#chapter__content > h1:nth-child(1)"
    }
  },
  
  "urls": {
    "search": "/search?q={query}&page={page}",
    "popular": "/top/month?page={page}",
    "latest": "/latest?page={page}"
  },
  
  "settings": {
    "delay_between_requests": 3000,
    "max_concurrent_requests": 1,
    "custom_headers": {
      "User-Agent": "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/112.0.0.0 Mobile Safari/537.36"
    },
    "reverse_chapter_order": true,
    "search_delay": 1500
  }
}
```

### AJAX Search Example
For sources with JavaScript-based search functionality:

```json
{
  "id": "ajax_novels",
  "name": "AJAX Novels",
  "base_url": "https://ajax-novels.com",
  "lang": "en",
  "version": "1.0",
  "author": "Yomu Team",
  "description": "Modern novel site with AJAX search functionality",
  
  "selectors": {
    "search": {
      "novel_list": ".search-results .novel-item",
      "novel_title": ".novel-title a",
      "novel_author": ".novel-author",
      "novel_cover": ".novel-cover img",
      "novel_url": ".novel-title a"
    },
    "popular": {
      "novel_list": ".popular-novels .novel-card",
      "novel_title": ".card-title a",
      "novel_author": ".card-author",
      "novel_cover": ".card-cover img",
      "novel_url": ".card-title a"
    },
    "novel": {
      "title": "h1.novel-title",
      "author": ".novel-author",
      "description": ".novel-description",
      "cover": ".novel-cover img",
      "status": ".novel-status",
      "genres": ".novel-genres .genre",
      "chapter_list": ".chapter-list .chapter-item",
      "chapter_title": ".chapter-title",
      "chapter_url": ".chapter-title a",
      "chapter_date": ".chapter-date"
    },
    "chapter": {
      "content": ".chapter-content",
      "title": ".chapter-title"
    }
  },
  
  "urls": {
    "search": "/search", // Not used for AJAX search but required for URL construction
    "popular": "/popular?page={page}",
    "novel_detail": "/novel/{id}"
  },
  
  "settings": {
    "delay_between_requests": 2000,
    "max_concurrent_requests": 1,
    "custom_headers": {
      "User-Agent": "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/112.0.0.0 Mobile Safari/537.36"
    },
    "search_delay": 1000,
    "ajax_search": {
      "search_page_url": "https://ajax-novels.com/search",
      "search_input_selector": "#search-input",
      "search_button_selector": "#search-btn",
      "wait_for_results_selector": ".search-results .novel-item",
      "results_container_selector": ".search-results",
      "no_results_selector": ".no-results-message",
      "loading_selector": ".loading-spinner",
      "max_wait_time": 12000,
      "additional_wait_time": 2000,
      "pre_search_script": "document.querySelector('.search-type-dropdown').value = 'title';",
      "post_search_script": "console.log('AJAX search initiated');",
      "search_trigger_events": ["click"],
      "clear_input_before_search": true,
      "simulate_typing": false,
      "typing_delay": 100
    }
  }
}
```

### When to Use AJAX Search

**Use AJAX search configuration when:**
1. The search functionality doesn't navigate to a new URL when you enter a query
2. Search results appear on the same page after clicking a search button
3. The page uses JavaScript/AJAX to fetch and display results dynamically
4. You can see a loading indicator or spinner when searching
5. The browser's address bar doesn't change when you perform a search
6. Network tab shows XHR/fetch requests instead of page navigation

**How to configure AJAX search:**
1. **Find the search page**: Navigate to the site's search page and note the URL
2. **Inspect the search form**: Right-click on the search input and "Inspect Element" to find the CSS selector
3. **Find the search button**: Right-click on the search button and note its CSS selector
4. **Identify result selectors**: Look for the container where results appear and individual result items
5. **Check for loading indicators**: Look for spinners or loading text that appears during search
6. **Test the configuration**: Use the browser's developer console to test your selectors

**Common AJAX search patterns:**
- **React/Vue.js sites**: Often use `#search-input` and `.search-button` patterns
- **jQuery sites**: May use `.search-form input` and `.search-form button` patterns
- **Custom implementations**: Vary widely but usually have consistent class names

### Installation Process
1. Create JSON file with proper configuration
2. Install via app's Repository tab or direct import
3. Extension manager validates configuration
4. Source becomes available in Sources tab
5. Can be enabled/disabled, pinned, or uninstalled

### Repository Support
**Supported Platforms**:
- **GitHub**: `https://github.com/user/repo`
- **GitLab**: `https://gitlab.com/user/repo`

The app automatically detects the repository type and uses the appropriate API to fetch JSON extension files.

---

## Android Development Learning Path

### Prerequisites (Complete Before Starting)
1. **Programming Fundamentals**
   - Basic programming concepts (variables, functions, loops, conditionals)
   - Object-oriented programming principles
   - Basic understanding of APIs and HTTP requests

### Phase 1: Kotlin Fundamentals (2-3 weeks)
**Why First**: Kotlin is the primary language for modern Android development

#### Core Kotlin Concepts
1. **Basic Syntax**
   - Variables (`val` vs `var`)
   - Data types and type inference
   - Functions and lambdas
   - Control structures (if, when, for, while)

2. **Object-Oriented Kotlin**
   - Classes and objects
   - Properties and methods
   - Inheritance and interfaces
   - Data classes and sealed classes

3. **Kotlin-Specific Features**
   - Null safety (`?`, `!!`, `?.`)
   - Extension functions
   - Higher-order functions
   - Scope functions (`let`, `also`, `run`, `apply`, `with`)

4. **Collections and Functional Programming**
   - Lists, Maps, Sets
   - Collection operations (`map`, `filter`, `fold`, etc.)
   - Sequences for lazy evaluation

**Practice Projects**:
- Simple calculator app
- Basic to-do list with classes
- Data manipulation exercises

### Phase 2: Android Fundamentals (3-4 weeks)
**Focus**: Core Android concepts and simple UI

#### Essential Concepts
1. **Android Project Structure**
   - Understanding modules, packages, and resources
   - Gradle build system basics
   - AndroidManifest.xml

2. **Activities and Basic UI**
   - Activity lifecycle
   - Creating layouts with XML
   - Basic views (TextView, Button, EditText, ImageView)
   - Linear and Constraint layouts

3. **Resources and Assets**
   - String resources and localization
   - Drawable resources
   - Themes and styles

4. **Basic User Interaction**
   - Click listeners
   - Input handling
   - Toasts and basic dialogs

**Practice Projects**:
- "Hello World" with custom styling
- Simple calculator with buttons
- Basic profile display app

### Phase 3: Intermediate Android UI (2-3 weeks)
**Focus**: More complex UI patterns and navigation

#### Key Topics
1. **Advanced Layouts**
   - RecyclerView and adapters
   - ViewPager2
   - CardView and Material Design components

2. **Navigation**
   - Navigation Component
   - Fragments and fragment lifecycle
   - Bottom navigation

3. **Material Design**
   - Material Theme
   - Common Material components (FAB, AppBar, etc.)
   - Design principles

**Practice Projects**:
- Simple news reader with RecyclerView
- Multi-tab app with ViewPager
- Material Design showcase app

### Phase 4: Data and Networking (3-4 weeks)
**Focus**: Data persistence and network operations

#### Critical Concepts
1. **Local Data Storage**
   - SharedPreferences
   - Room Database (Entity, DAO, Database)
   - File storage

2. **Networking**
   - HTTP fundamentals
   - OkHttp library
   - JSON parsing with Gson
   - Retrofit for API calls

3. **Threading and Coroutines**
   - Main vs background threads
   - Kotlin Coroutines basics
   - `suspend` functions
   - Dispatchers and scope

**Practice Projects**:
- Simple note-taking app with Room
- Weather app with API integration
- Offline-first data app

### Phase 5: Advanced Architecture (4-5 weeks)
**Focus**: Modern Android architecture patterns used in Yomu

#### Architecture Components
1. **MVVM Pattern**
   - Model-View-ViewModel separation
   - LiveData and StateFlow
   - Data binding

2. **Dependency Injection**
   - Dependency injection concepts
   - Dagger/Hilt basics
   - Providing dependencies

3. **Repository Pattern**
   - Abstracting data sources
   - Combining local and remote data
   - Single source of truth

4. **Background Processing**
   - WorkManager
   - Services and broadcast receivers
   - Notifications

**Practice Projects**:
- Simple e-commerce app with proper architecture
- Background sync app
- Multi-module app with DI

### Phase 6: Advanced Features (3-4 weeks)
**Focus**: Specialized features used in Yomu

#### Specialized Topics
1. **WebView Integration**
   - Embedding web content
   - JavaScript bridges
   - Custom WebView clients

2. **File Management**
   - External storage
   - Download management
   - File operations

3. **Custom Views and Drawing**
   - Custom view creation
   - Canvas and Paint APIs
   - Touch event handling

4. **Accessibility and TTS**
   - Text-to-speech integration
   - Accessibility services
   - Content descriptions

**Practice Projects**:
- Simple web browser
- Custom drawing app
- Text reader with TTS

### Phase 7: Testing and Optimization (2-3 weeks)
**Focus**: Quality and performance

#### Essential Skills
1. **Testing**
   - Unit testing with JUnit
   - Android instrumentation tests
   - Testing with coroutines

2. **Performance**
   - Memory leaks and profiling
   - Database optimization
   - Network optimization

3. **Publishing**
   - APK generation
   - Play Store guidelines
   - Crash reporting

### Total Timeline: 20-26 weeks (5-6 months)

---

## Technologies Used in Yomu

### Core Android Technologies

#### 1. **Kotlin (Programming Language)**
- **Purpose**: Primary development language
- **Why**: Concise, null-safe, fully interoperable with Java
- **Key Features Used**:
  - Coroutines for asynchronous programming
  - Extension functions for utility methods
  - Data classes for models
  - Sealed classes for state management

#### 2. **Android Jetpack Components**
- **Navigation Component**: Fragment navigation and deep linking
- **Room Database**: Local data persistence with SQL abstraction
- **WorkManager**: Background task scheduling and execution
- **LiveData/StateFlow**: Reactive data observation
- **ViewModel**: UI-related data management with lifecycle awareness
- **View Binding**: Type-safe view references

#### 3. **Dependency Injection - Hilt**
- **Purpose**: Manage object dependencies and lifecycle
- **Benefits**: Testability, modularity, reduced boilerplate
- **Usage in Yomu**: Database injection, repository injection, manager injection

### UI and Design Technologies

#### 4. **Material Design Components**
- **BottomNavigationView**: Main app navigation
- **RecyclerView**: Efficient list display (library, chapters, etc.)
- **ViewPager2**: Chapter reading navigation
- **FloatingActionButton**: Quick actions
- **Bottom Sheets**: Options and filters

#### 5. **WebView**
- **Purpose**: Display formatted chapter content
- **Features**: Custom CSS injection, JavaScript bridge, zoom controls
- **Why Used**: Flexible text rendering with HTML/CSS support

### Data and Networking

#### 6. **OkHttp**
- **Purpose**: HTTP client for network requests
- **Features**: Connection pooling, request/response interception, timeout handling
- **Usage**: Fetching novel data, downloading chapters, repository management

#### 7. **Jsoup**
- **Purpose**: HTML parsing and DOM manipulation
- **Usage**: Extracting novel data from websites based on CSS selectors
- **Why Important**: Core of extension system functionality

#### 8. **Gson**
- **Purpose**: JSON serialization/deserialization
- **Usage**: Extension configuration parsing, API response handling

### Image Loading

#### 9. **Glide**
- **Purpose**: Efficient image loading and caching
- **Features**: Memory management, placeholder images, transformation
- **Usage**: Novel cover images, author avatars

### Background Processing

#### 10. **Kotlin Coroutines**
- **Purpose**: Asynchronous programming without blocking UI
- **Key Concepts**: 
  - `suspend` functions for non-blocking operations
  - Different dispatchers (Main, IO, Default)
  - Flow for reactive streams
- **Usage**: Network requests, database operations, file I/O

#### 11. **WorkManager**
- **Purpose**: Reliable background work execution
- **Features**: Constraints-based execution, retry logic, work chaining
- **Usage**: Novel updates checking, chapter downloads

### Text Processing

#### 12. **TextToSpeech (TTS)**
- **Purpose**: Convert text to spoken audio
- **Features**: Speed/pitch control, sentence-by-sentence playbook
- **Usage**: Accessibility and hands-free reading

### File Management

#### 13. **Android File System APIs**
- **Internal Storage**: App-private data (database, preferences)
- **External Storage**: Downloaded chapters, backup files
- **Scoped Storage**: Android 10+ compliant file access

### Build and Configuration

#### 14. **Gradle with Kotlin DSL**
- **Purpose**: Build automation and dependency management
- **Features**: Multi-module builds, build variants, plugin management
- **Configuration**: `build.gradle.kts` files

#### 15. **Android Build Tools**
- **Compilation**: Kotlin compiler, R8 obfuscation
- **APK Generation**: Debug and release builds
- **Testing**: Unit test and instrumentation test runners

---

## Key Components Deep Dive

### Architecture Overview
```
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│   UI Layer      │    │  Domain Layer   │    │   Data Layer    │
│                 │    │                 │    │                 │
│ • Activities    │◄──►│ • Repositories  │◄──►│ • Room Database │
│ • Fragments     │    │ • Use Cases     │    │ • Network APIs  │
│ • ViewModels    │    │ • Models        │    │ • File System   │
└─────────────────┘    └─────────────────┘    └─────────────────┘
```

### 1. Data Layer Components

#### Room Database (`AppDatabase`)
**Entities**:
- `Novel`: Core book information
- `Chapter`: Individual chapter data  
- `Extension`: Installed source metadata
- `TrackedRepo`: Repository tracking
- `ReadingHistory`: User activity tracking
- `DownloadTask`: Download queue management

**DAOs (Data Access Objects)**:
- `NovelDao`: Novel CRUD operations
- `ChapterDao`: Chapter management
- `ExtensionDao`: Extension lifecycle
- `TrackedRepoDao`: Repository management

#### Repository Pattern
- **`NovelRepository`**: Abstracts novel data access
- **`ExtensionRepository`**: Manages extension data
- **Single Source of Truth**: Repositories coordinate between local and remote data

### 2. Extension System Architecture

#### Core Classes
1. **`ExtensionSource`** (Interface)
   - Defines contract for all sources
   - Methods: `searchNovels()`, `getNovelDetails()`, `getChapterList()`, `getChapterContent()`

2. **`JsonExtensionSource`** (Implementation)
   - JSON-configured source implementation
   - Uses CSS selectors to extract data
   - Handles pagination and error recovery

3. **`ExtensionManager`** (Coordinator)
   - Loads and manages all extensions
   - Handles installation/uninstallation
   - Provides extension discovery

4. **`ExtensionConfig`** (Data Model)
   - Represents JSON configuration
   - Includes selectors, URLs, and settings
   - Validation and parsing logic

### 3. Reading System Components

#### ReaderActivity Architecture
```
ReaderActivity
├── ReaderViewModel (State Management)
├── ChapterPagerAdapter (ViewPager2)
├── ReaderFragment (Individual Chapters)
└── TTSManager (Text-to-Speech)
```

**Key Features**:
- **Immersive Mode**: Fullscreen reading experience
- **Progress Tracking**: Automatic bookmark saving
- **Theme System**: Day/night modes with customization
- **TTS Integration**: Sentence-level audio playback

#### TTS System
- **Sentence Parsing**: Uses `BreakIterator` for accurate segmentation
- **Progress Persistence**: Saves current sentence across app restarts
- **Callback System**: Notifies UI of playback progress
- **Speed/Pitch Control**: Customizable audio parameters

### 4. Download System Architecture

#### WorkManager Implementation
```
DownloadWorker
├── Novel Update Worker (Periodic)
├── Chapter Download Worker (One-time)
└── Download Queue Management
```

**Features**:
- **Queue Management**: FIFO download processing
- **Constraint-based**: WiFi-only, battery optimization
- **Error Handling**: Retry logic with exponential backoff
- **Progress Tracking**: Real-time download status

### 5. Networking Layer

#### HTTP Stack
```
OkHttpClient
├── Interceptors (Logging, Headers)
├── Connection Pooling
├── Timeout Configuration
└── SSL Certificate Handling
```

**Request Flow**:
1. Extension makes request through `ExtensionSource`
2. `JsonExtensionSource` constructs URL from template
3. OkHttp executes request with appropriate headers
4. Jsoup parses HTML response
5. CSS selectors extract required data
6. Results mapped to app models

### 6. State Management

#### ViewModel Pattern
- **`LibraryViewModel`**: Library state and operations
- **`ReaderViewModel`**: Reading progress and chapter navigation
- **`DownloadQueueViewModel`**: Download management
- **`RepositoriesViewModel`**: Extension repository management

#### Reactive Streams
- **StateFlow**: Hot observable for UI state
- **Flow**: Cold observable for data streams
- **LiveData**: Lifecycle-aware observable (legacy support)

### 7. Settings and Preferences

#### AppModeManager
- **Offline Mode**: Network restriction enforcement
- **Incognito Mode**: History tracking suspension
- **Shared Preferences**: Persistent configuration storage

#### Theme System
- **Dynamic Theming**: Runtime theme switching
- **Custom CSS**: Reader appearance customization
- **Material Design**: Consistent UI theming

### 8. File Management

#### Storage Architecture
```
Internal Storage
├── /databases (Room SQLite files)
├── /extensions (JSON configurations)
├── /cache (Temporary files)
└── /shared_prefs (Settings)

External Storage
├── /downloads (Chapter content)
├── /backups (Export files)
└── /covers (Cached images)
```

**Access Patterns**:
- **Scoped Storage**: Android 10+ compliant
- **Cache Management**: LRU eviction for images
- **Backup System**: Full data export/import

This documentation provides a comprehensive overview of the Yomu application architecture and a structured learning path for Android development. The app demonstrates modern Android development practices and can serve as an excellent learning resource for understanding complex app architecture.
