import fs from 'node:fs'
import path from 'node:path'
import { fileURLToPath } from 'node:url'
import { execSync } from 'node:child_process'
import type { MarkdownRenderer } from 'vitepress'

const root = fileURLToPath(new URL('../../', import.meta.url))
const repo = 'https://github.com/Kaloyan501/ServerFuser'
const sha = process.env.GITHUB_SHA
    ?? (() => { try { return execSync('git rev-parse HEAD', { cwd: root }).toString().trim() } catch { return 'main' } })()

function lineOf(file: string, needle: string, page: string): number {
    const lines = fs.readFileSync(path.join(root, file), 'utf8').split('\n')
    let i = lines.findIndex(l => l.includes(`#region ${needle}`))
    if (i < 0) i = lines.findIndex(l => l.includes(needle))
    if (i < 0) throw new Error(`[src-link] "${needle}" not found in ${file} (linked from ${page})`)
    return i + 1
}

export function srcLinks(md: MarkdownRenderer) {
    md.core.ruler.push('src_links', state => {
        for (const block of state.tokens) {
            for (const t of block.children ?? []) {
                if (t.type !== 'link_open') continue
                const href = t.attrGet('href')
                if (!href?.startsWith('src:')) continue
                const [file, symbol] = href.slice(4).split('#')
                const line = symbol ? lineOf(file, decodeURIComponent(symbol), state.env?.relativePath) : undefined
                t.attrSet('href', `${repo}/blob/${sha}/${file}${line ? `#L${line}` : ''}`)
                t.attrJoin('class', 'src-link')
            }
        }
    })
}