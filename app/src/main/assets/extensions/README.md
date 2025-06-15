# Yomu Extensions Guide

This directory contains example extensions that demonstrate how to add new web novel sources to Yomu.

## Extension Types

### JSON Extensions
JSON extensions are the easiest way to add new sources. They use CSS selectors to define how to extract data from web pages.

**Files:**
- `example_royalroad.json` - Shows how to configure Royal Road
- `example_novelfull.json` - Shows how to configure NovelFull

### Kotlin Extensions (Advanced)
For more complex scraping logic, you can create Kotlin extensions. These allow custom parsing logic, authentication, and advanced features.

**File:**
- `ExampleExtension.kt` - Example Kotlin extension for WebNovel.com

## JSON Extension Structure

```json
{
  "id": "unique_id",
  "name": "Display Name", 
  "base_url": "https://example.com",
  "lang": "en",
  "version": "1.0",
  "author": "Your Name",
  "description": "Description of the source",
  "selectors": {
    "search": {
      "novel_list": ".novel-list .item",
      "novel_title": ".title a",
      "novel_author": ".author",
      "novel_cover": ".cover img",
      "novel_url": ".title a"
    },
    "novel": {
      "title": "h1.title",
      "author": ".author-name",
      "description": ".description",
      "cover": ".cover img",
      "chapter_list": ".chapter-list li",
      "chapter_title": ".chapter-title a",
      "chapter_url": ".chapter-title a"
    },
    "chapter": {
      "content": ".chapter-content"
    }
  },
  "urls": {
    "search": "/search?q={query}&page={page}",
    "popular": "/popular?page={page}",
    "latest": "/latest?page={page}"
  },
  "settings": {
    "delay_between_requests": 3000,
    "search_delay": 1000
  }
}
```

## Installing Extensions

1. **Via JSON File:**
   - Save the JSON file to your device
   - Open Yomu → Sources tab
   - Tap "Add Extension" 
   - Select the JSON file

2. **Via Share:**
   - Share a JSON extension file to Yomu
   - It will be automatically imported

## Creating Your Own Extensions

### Step 1: Analyze the Target Website

1. Open the website in a browser
2. Use developer tools (F12) to inspect elements
3. Find CSS selectors for:
   - Search results
   - Novel information  
   - Chapter lists
   - Chapter content

### Step 2: Create JSON Configuration

1. Start with an example JSON file
2. Update the `base_url`, `name`, and `id`
3. Update CSS selectors based on your analysis
4. Test the extension in Yomu

### Step 3: Fine-tune Settings

- Adjust `delay_between_requests` to avoid being blocked
- Add custom headers if needed
- Set appropriate language code

## CSS Selector Tips

- Use browser developer tools to find selectors
- Test selectors in browser console: `document.querySelectorAll('your-selector')`
- Prefer class names over complex selectors
- Use descendant selectors when needed: `.parent .child`
- For text content that contains specific text: `:contains('Status')`

## Common Issues

1. **No Results Found:**
   - Check if selectors are correct
   - Verify the search URL format
   - Check if site requires JavaScript

2. **Getting Blocked:**
   - Increase delay between requests
   - Add more realistic headers
   - Use different User-Agent strings

3. **Content Not Loading:**
   - Check if site uses JavaScript rendering
   - Verify chapter content selectors
   - Check for anti-scraping measures

## Legal Notice

- Only create extensions for sites that allow web scraping
- Respect robots.txt and terms of service
- Don't overload servers with requests
- Consider reaching out to site owners for permission

## Contributing

To contribute your extensions to the Yomu project:

1. Test your extension thoroughly
2. Follow the JSON structure guidelines
3. Include proper metadata (author, description, version)
4. Submit via GitHub pull request

## Support

If you need help creating extensions:
- Check existing examples first
- Open an issue on GitHub
- Join the community discussions 