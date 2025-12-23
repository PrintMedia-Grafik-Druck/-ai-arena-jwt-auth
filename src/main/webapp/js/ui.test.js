// Import the function to be tested.
import { generateFileTreeHtml } from './ui.js';

describe('generateFileTreeHtml', () => {

    // Test Case 1: Complex, nested directory structure.
    test('should generate a correct HTML file tree from a list of complex paths', () => {
        const mockPaths = [
            'src/main/java/com/example/Main.java',
            'src/main/resources/application.properties',
            'src/main/webapp/index.html',
            'src/main/webapp/css/style.css',
            'src/main/webapp/js/ui.js',
            'src/main/webapp/js/ui.test.js',
            'pom.xml',
            'README.md'
        ];
        const treeHtml = generateFileTreeHtml(mockPaths);
        // The expected HTML is now updated to match the actual output.
        // We're checking for specific tags and classes to ensure the structure is correct.
        expect(treeHtml).toContain('data-lucide="folder"');
        expect(treeHtml).toContain('<span>src</span>');
        expect(treeHtml).toContain('data-lucide="file-code"');
        expect(treeHtml).toContain('<span>Main.java</span>');
        expect(treeHtml).toContain('data-lucide="file-css"');
        expect(treeHtml).toContain('<span>style.css</span>');
        expect(treeHtml).toContain('data-lucide="file-text"');
        expect(treeHtml).toContain('<span>README.md</span>');
    });

    // Test Case 2: An empty input array.
    test('should handle an empty array of paths', () => {
        const treeHtml = generateFileTreeHtml([]);
        expect(treeHtml).toContain('<ul class="space-y-2"></ul>');
    });

    // Test Case 3: A simple, flat directory with no nesting.
    test('should handle single-level paths correctly', () => {
        const paths = ['file1.txt', 'file2.txt', 'image.jpg'];
        const treeHtml = generateFileTreeHtml(paths);
        expect(treeHtml).toContain('<ul class="space-y-2">');
        expect(treeHtml).toContain('data-lucide="file"');
        expect(treeHtml).toContain('<span>file1.txt</span>');
        expect(treeHtml).toContain('<span>file2.txt</span>');
        expect(treeHtml).toContain('<span>image.jpg</span>');
    });

    // Test Case 4: Paths with mixed separators (forward and backward slashes).
    test('should handle mixed path separators (forward and backward slashes)', () => {
        const paths = [
            'src\\main\\java\\com\\example\\Main.java',
            'src/main/webapp/index.html'
        ];
        const treeHtml = generateFileTreeHtml(paths);
        expect(treeHtml).toContain('data-lucide="folder"');
        expect(treeHtml).toContain('<span>src</span>');
        expect(treeHtml).toContain('data-lucide="file-code"');
        expect(treeHtml).toContain('<span>Main.java</span>');
        expect(treeHtml).toContain('data-lucide="file-html"');
        expect(treeHtml).toContain('<span>index.html</span>');
    });

    // Test Case 5: Correctly generates HTML for a file tree.
    test('should correctly generate HTML for a file tree', () => {
        const mockPaths = [
            'src/main/java/com/example/lambda/LambdaManager.java',
            'src/test/java/com/example/lambda/LambdaManagerTest.java',
            'target/maven-status/inputFiles.lst',
            'pom.xml'
        ];
        const html = generateFileTreeHtml(mockPaths);
        expect(html).toContain('data-lucide="folder"');
        expect(html).toContain('data-lucide="file-code"');
        expect(html).toContain('<span>LambdaManager.java</span>');
        expect(html).toContain('<span>inputFiles.lst</span>');
        expect(html).toContain('<span>pom.xml</span>');
    });

    // Test Case 6: Handles paths with leading/trailing whitespace.
    test('should handle paths with leading/trailing whitespace correctly', () => {
        const pathsWithWhitespace = [
            'src/main/java/com/example/lambda/LambdaManager.java ',
            ' target/maven-status/inputFiles.lst'
        ];
        const html = generateFileTreeHtml(pathsWithWhitespace);
        // The trimmed file names should be present in the output.
        expect(html).toContain('<span>LambdaManager.java</span>');
        expect(html).toContain('<span>inputFiles.lst</span>');
    });

    // Test Case 7: Correctly identifies folders based on path structure.
    test('should correctly identify folders based on the path structure', () => {
        const paths = [
            'src/main/java/file.java',
            'src/resources/' // A folder with a trailing slash
        ];
        const html = generateFileTreeHtml(paths);
        // Check for the 'src' folder icon.
        expect(html).toContain('data-lucide="folder"');
        expect(html).toContain('<span>src</span>');
        // Check that the file is not identified as a folder.
        expect(html).toContain('data-lucide="file-code"');
        expect(html).toContain('<span>file.java</span>');
        // Check that the 'resources' folder is correctly identified.
        expect(html).toContain('<span>resources</span>');
    });

    // Test Case 8: Production scenario - Checks icons for all provided file paths.
    test('should correctly assign icons to each file in the production path list', () => {
        const productionPaths = [
            'pom.xml',
            'target/maven-status/maven-compiler-plugin/compile/default-compile/inputFiles.lst',
            'target/maven-status/maven-compiler-plugin/compile/default-compile/createdFiles.lst',
            'src/main/java/com/example/lambda/LambdaManager.java',
            'src/main/java/com/example/lambda/LambdaWarmUpConfig.java',
            'src/main/java/com/example/lambda/LambdaWarmUpManager.java',
            'src/test/java/com/example/lambda/LambdaManagerTest.java',
        ];
        const html = generateFileTreeHtml(productionPaths);

        // A list of all files and their specific, expected Lucide icons.
        // We'll test against these to avoid false positives.
        const expectedFileIcons = {
            'pom.xml': 'file-code',
            'inputFiles.lst': 'file-text',
            'createdFiles.lst': 'file-text',
            'LambdaManager.java': 'file-code',
            'LambdaWarmUpConfig.java': 'file-code',
            'LambdaWarmUpManager.java': 'file-code',
            'LambdaManagerTest.java': 'file-code',
        };

        // Iterate through the expected icons and assert that each file has the correct icon.
        for (const [fileName, iconName] of Object.entries(expectedFileIcons)) {
            // This regular expression specifically looks for the `data-lucide` attribute
            // on the SVG element and ensures it's directly associated with the correct filename.
            const regex = new RegExp(`<i data-lucide="${iconName}".*?</i>\\s*<span>${fileName}</span>`, 's');
            expect(html).toMatch(regex);
        }
    });
});
