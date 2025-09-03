#!/usr/bin/env node

const fs = require('fs');
const path = require('path');
const { exec } = require('child_process');
const chokidar = require('chokidar');

// Load configuration
const config = JSON.parse(fs.readFileSync('./code-analysis-config.json', 'utf8'));

// Create reports directory
const reportsDir = config.reporting.reportPath;
if (!fs.existsSync(reportsDir)) {
    fs.mkdirSync(reportsDir, { recursive: true });
}

// Analysis functions
const runAnalysis = (filePath, changeType) => {
    console.log(`\n🔍 Analyzing ${changeType}: ${filePath}`);
    const timestamp = new Date().toISOString();
    
    // Run different checks based on file type
    const ext = path.extname(filePath);
    const analyses = [];
    
    if (ext === '.java' || ext === '.kt') {
        analyses.push(runJavaKotlinAnalysis(filePath));
    } else if (ext === '.xml') {
        analyses.push(runXmlAnalysis(filePath));
    }
    
    Promise.all(analyses).then(results => {
        saveReport(filePath, results, timestamp);
    });
};

const runJavaKotlinAnalysis = (filePath) => {
    return new Promise((resolve) => {
        const results = {
            file: filePath,
            issues: [],
            metrics: {}
        };
        
        // Run Android Lint
        exec(`./gradlew lint --quiet`, (error, stdout, stderr) => {
            if (stdout.includes(filePath)) {
                results.issues.push({
                    type: 'lint',
                    severity: 'warning',
                    message: 'Lint issues detected'
                });
            }
        });
        
        // Check for common issues
        const content = fs.readFileSync(filePath, 'utf8');
        
        // Memory leak detection
        if (content.includes('static') && content.includes('Context')) {
            results.issues.push({
                type: 'memory-leak',
                severity: 'error',
                message: 'Potential memory leak: static Context reference'
            });
        }
        
        // Security checks
        if (content.includes('http://') && !content.includes('https://')) {
            results.issues.push({
                type: 'security',
                severity: 'warning',
                message: 'Insecure HTTP connection detected'
            });
        }
        
        // Code metrics
        results.metrics = {
            lines: content.split('\n').length,
            classes: (content.match(/class\s+\w+/g) || []).length,
            methods: (content.match(/fun\s+\w+|public\s+\w+\s*\(/g) || []).length
        };
        
        resolve(results);
    });
};

const runXmlAnalysis = (filePath) => {
    return new Promise((resolve) => {
        const results = {
            file: filePath,
            issues: [],
            metrics: {}
        };
        
        const content = fs.readFileSync(filePath, 'utf8');
        
        // Check for hardcoded strings
        if (filePath.includes('/res/layout/') && content.includes('android:text="') && !content.includes('@string/')) {
            results.issues.push({
                type: 'i18n',
                severity: 'warning',
                message: 'Hardcoded string detected, use string resources'
            });
        }
        
        // Check for deprecated attributes
        if (content.includes('fill_parent')) {
            results.issues.push({
                type: 'deprecated',
                severity: 'warning',
                message: 'Deprecated attribute "fill_parent", use "match_parent"'
            });
        }
        
        resolve(results);
    });
};

const saveReport = (filePath, results, timestamp) => {
    const report = {
        timestamp,
        file: filePath,
        results,
        summary: {
            totalIssues: results.reduce((sum, r) => sum + r.issues.length, 0),
            criticalIssues: results.reduce((sum, r) => 
                sum + r.issues.filter(i => i.severity === 'error').length, 0)
        }
    };
    
    const reportFile = path.join(reportsDir, `${path.basename(filePath)}_${Date.now()}.json`);
    fs.writeFileSync(reportFile, JSON.stringify(report, null, 2));
    
    // Console output
    if (report.summary.totalIssues > 0) {
        console.log(`❗ Found ${report.summary.totalIssues} issues (${report.summary.criticalIssues} critical)`);
        results.forEach(r => {
            r.issues.forEach(issue => {
                const icon = issue.severity === 'error' ? '🔴' : '🟡';
                console.log(`  ${icon} ${issue.type}: ${issue.message}`);
            });
        });
    } else {
        console.log('✅ No issues found');
    }
};

// Watch for file changes
if (config.analysis.automatic.enabled) {
    console.log('🚀 Starting automatic code analyzer...');
    console.log('📁 Watching paths:', config.analysis.automatic.watchPaths);
    
    const watcher = chokidar.watch(config.analysis.automatic.watchPaths, {
        ignored: /(^|[\/\\])\../,
        persistent: true
    });
    
    watcher
        .on('add', path => runAnalysis(path, 'new file'))
        .on('change', path => runAnalysis(path, 'change'))
        .on('unlink', path => console.log(`File removed: ${path}`));
    
    console.log('\n👀 Watching for changes... (Press Ctrl+C to stop)\n');
}
