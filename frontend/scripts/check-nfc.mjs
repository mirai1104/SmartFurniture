import { globSync, readFileSync } from 'node:fs'

const files = globSync('**/*.{tsx,ts,html,css}', {
  exclude: ['node_modules/**', 'dist/**'],
})
const decoder = new TextDecoder('utf-8', { fatal: true })
for (const file of files) {
  const source = decoder.decode(readFileSync(file))
  if (source !== source.normalize('NFC')) {
    console.error(`${file} cần được chuẩn hóa Unicode NFC.`)
    process.exitCode = 1
  }
}
console.log(`Đã kiểm tra NFC cho ${files.length} tệp.`)
