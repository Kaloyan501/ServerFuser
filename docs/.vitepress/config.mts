import { defineConfig } from 'vitepress'

export default defineConfig({
    title: 'ServerFuser',
    description: 'Fuse several Minecraft servers into one network',
    base: '/ServerFuser/',
    themeConfig: {
        search: { provider: 'local' },
        outline: [2, 3],
        nav: [
            { text: 'Docs', link: '/overview/' },
            { text: 'GitHub', link: 'https://github.com/Kaloyan501/ServerFuser' },
        ],
        sidebar: [
            { text: 'Overview', items: [
                { text: 'What is ServerFuser', link: '/overview/' },
                { text: 'Project Structure', link: '/overview/project_structure.md' },
            ]},
            { text: 'Subprojects', items: [
                { text: 'Proxy', link: '/subprojects/proxy.md' },
                { text: 'Protocol', link: '/subprojects/protocol.md'},
                { text: 'NeoForge', link: '/subprojects/neoforge.md'},
                { text: 'Fabric', link: '/subprojects/fabric.md'},
                { text: 'Common', link: '/subprojects/common.md'}
            ]},
            { text: 'Packets', items: [
                { text: 'How packets fit together', link: '/packets/' },
                { text: 'Defining a packet', link: '/packets/definition' },
                { text: 'Wire format', link: '/packets/wire-format' },
                { text: 'Adding and maintaining', link: '/packets/maintaining' },
            ]},
        ],
    },
})
