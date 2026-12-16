import { saveEdition } from '../scripts/newsroom.mjs'
import { existsSync } from 'node:fs'

if (process.env.GITHUB_WORKFLOW !== 'Validate newsroom') throw Error('This fixture is only for the isolated validation checkout')
if (!existsSync('editions/2025-01-01-berlin')) {
  const title = 'Check search and Markdown rendering in a sample Java brief'
  const body = 'This synthetic brief lets the offline test check the Java topic index, the morning edition and the archive. Open the permanent link and look for the word `java` in an inline code element. A separate check verifies that the RSS item and sitemap point to the same page.'
  const item = {id:'fixture',kind:'feed',url:'https://example.org/fixture',title,tags:['Java'],
    published:'2024-12-31T23:00:00Z',publisher:'Sample & Co',text:''}
  saveEdition('editions','2025-01-01-berlin',[{item,title,body}])
}
