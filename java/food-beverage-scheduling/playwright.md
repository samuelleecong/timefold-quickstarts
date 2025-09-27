# Playwright MCP Testing Guide

## Basic Navigation Commands

### Navigate to Application
```javascript
await page.goto('http://localhost:8080');
```

### Refresh Page (clears cache)
```javascript
await page.goto('http://localhost:8080');
```

### Take Screenshot
```javascript
await page.screenshot({ path: 'results.png', fullPage: true });
```

## Core Application Testing

### Generate Demo Data
```javascript
// Click generate button
await page.getByRole('button', { name: ' Generate Demo Data' }).click();

// Or select different data size first
await page.selectOption('select', 'SMALL');  // or 'NORMAL', 'LARGE'
await page.getByRole('button', { name: ' Generate Demo Data' }).click();
```

### Run Solver
```javascript
await page.getByRole('button', { name: ' Solve' }).click();
```

### Stop Solver
```javascript
await page.getByRole('button', { name: ' Stop solving' }).click();
```

### Wait for Completion
```javascript
// Wait for solver to finish (adjust time as needed)
await new Promise(f => setTimeout(f, 15 * 1000));

// Or wait for specific text/element
await page.waitForText('Score:');
```

## Extracting Information

### Get Page Snapshot
```javascript
// Returns structured data about all page elements
const snapshot = await page.locator('body').textContent();
```

### Check Console Messages
```javascript
// Get browser console output
const messages = await page.evaluate(() => console.log('Debug checkpoint'));
```

### Monitor Network Requests
```javascript
// See all API calls
await page.route('**/*', route => {
  console.log(route.request().url());
  route.continue();
});
```

## Key Metrics to Monitor

### Solver Performance
- **Score Format**: `hard/medium/soft` (e.g., `-270hard/0medium/698soft`)
- **Hard constraints**: Must be 0 for valid solutions
- **Medium/Soft**: Lower is better for optimization goals

### Data Statistics
- **Employee count**: Verify correct number generated
- **Shift count**: Check total shifts created
- **Understaffed shifts**: Should decrease after solving
- **Missing certifications**: Indicates constraint violations

### Schedule Quality
- **Shift assignments**: Format `(assigned/needed)` in visualization
- **Empty shifts**: Look for `(0/X)` patterns indicating assignment failures
- **Distribution**: Check if assignments are balanced across time periods

## Common Test Patterns

### Complete Solve Cycle
```javascript
await page.goto('http://localhost:8080');
await page.getByRole('button', { name: ' Generate Demo Data' }).click();
await page.getByRole('button', { name: ' Solve' }).click();
await new Promise(f => setTimeout(f, 30 * 1000)); // Wait for completion
```

### Compare Data Sizes
```javascript
const sizes = ['SMALL', 'NORMAL', 'LARGE'];
for (const size of sizes) {
  await page.selectOption('select', size);
  await page.getByRole('button', { name: ' Generate Demo Data' }).click();
  // Record metrics for comparison
}
```

### Performance Testing
```javascript
const startTime = Date.now();
await page.getByRole('button', { name: ' Solve' }).click();
await page.waitForText('Score:'); // Wait for completion
const solveTime = Date.now() - startTime;
console.log(`Solve time: ${solveTime}ms`);
```

## Running Development Server

### Background Development Mode
```bash
# Run Quarkus dev mode in background with logs to file
nohup mvn quarkus:dev > quarkus-dev.log 2>&1 &

# Monitor logs continuously
tail -f quarkus-dev.log

# Stop background process
pkill -f "mvn quarkus:dev"
```

## Debugging Tips

### General
1. **Always refresh between tests** to avoid cached state
2. **Wait for operations to complete** before checking results
3. **Take screenshots** to capture visual state for analysis
4. **Monitor browser console** for errors or debug output

### Solver-Specific
1. **Check hard constraints first** - they must be satisfied
2. **Look for patterns in failures** (e.g., specific time periods, restaurant types)
3. **Verify data generation** completed successfully before solving
4. **Monitor solver termination** - did it finish or hit time limit?

### Performance Analysis
1. **Compare different data sizes** to understand scaling
2. **Time operations** to identify bottlenecks
3. **Check constraint violations** to understand solution quality
4. **Analyze assignment patterns** for business logic correctness