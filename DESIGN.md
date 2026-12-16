---
name: The Main Thread News
description: A twice-daily technical newspaper for developers
colors:
  paper: "#fcfbf7"
  ink: "#1b2122"
  accent: "#b12c1e"
  muted: "#565952"
  rule: "#c9c8bf"
typography:
  display:
    fontFamily: "Newsreader, Georgia, serif"
    fontSize: "clamp(1.5rem, 8.25vw, 6rem)"
    fontWeight: 710
    lineHeight: 1
    letterSpacing: "-0.025em"
  headline:
    fontFamily: "Newsreader, Georgia, serif"
    fontSize: "clamp(2.65rem, 4.55vw, 3.9rem)"
    fontWeight: 610
    lineHeight: 1.04
    letterSpacing: "-0.017em"
  body:
    fontFamily: "Newsreader, Georgia, serif"
    fontSize: "1.25rem"
    fontWeight: 420
    lineHeight: 1.5
  navigation:
    fontFamily: "Libre Franklin, system-ui, sans-serif"
    fontSize: "0.89rem"
    fontWeight: 560
    lineHeight: 1.4
spacing:
  gutter: "clamp(1.25rem, 3vw, 2.5rem)"
  space: "clamp(1.6rem, 3vw, 2.5rem)"
---

# The Main Thread News

## Overview

Readers can scan a morning edition, read a brief in place and follow its publisher link. The headline opens a permanent page. The archive keeps each edition’s date and region together.

## Colors

Dark ink on warm paper carries the reporting. Red marks the italic *News* in the masthead, the active topic, links and focus outlines. A thin rule separates articles. Double rules set off the masthead and footer.

## Typography

Use Newsreader for headlines and prose, Libre Franklin for navigation, dates and source credits, and monospace for code. Both variable families use locally hosted Latin subsets from Fontsource 5.3.1. Their SIL Open Font Licenses are in [public/fonts](public/fonts).

## Layout

The front page spans up to 74rem. The first row pairs a lead and a secondary brief for editions of two or five stories. Otherwise the lead occupies the row, with the headline and summary side by side. Lead headlines over 80 characters have a smaller desktop size to keep the columns balanced.

At 48rem and below, each article flows as one column. The topic navigation wraps onto two lines on small phones. Individual briefs and the editorial notes use a narrower measure.

## Components

- Keep the edition date separate from the source date. Label Hacker News submission dates explicitly.
- Link the publisher name to the original article. A small diagonal arrow identifies outbound links.
- Search opens in place. Escape and Close restore focus to the search button. Topic pages and the archive remain available without JavaScript.
