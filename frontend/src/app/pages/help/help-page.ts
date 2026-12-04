import { ChangeDetectionStrategy, Component, computed, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Icon } from '../../shared/icon';
import { ABOUT, HELP_TOPICS, HelpTopic } from './help-topics';

/** One entry of the A–Z index: a keyword and the topic it leads to. */
interface KeywordEntry {
  keyword: string;
  topic: HelpTopic;
}

/** Help centre: search, topic list, A–Z keyword index and one page per topic (/help/:topic). */
@Component({
  selector: 'app-help-page',
  imports: [RouterLink, Icon],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './help-page.html',
  styleUrl: './help-page.css',
})
export class HelpPage {
  /** Route parameter /help/:topic */
  readonly topic = input<string>();

  protected readonly topics = HELP_TOPICS;
  protected readonly about = ABOUT;
  protected readonly query = signal('');

  /** The topic for /help/:topic, or null on the help home page. */
  protected readonly current = computed(() => HELP_TOPICS.find((topic) => topic.slug === this.topic()) ?? null);
  /** True for /help/something-that-does-not-exist; shows a "topic not found" message. */
  protected readonly unknownTopic = computed(() => this.topic() !== undefined && this.current() === null);

  /**
   * Search results: topics containing every word typed, in any order, ignoring case and accents
   * ("categoria" finds "categoría"). No words = every topic.
   */
  protected readonly results = computed(() => {
    const words = normalise(this.query()).split(/\s+/).filter(Boolean);
    if (words.length === 0) {
      return HELP_TOPICS;
    }
    return HELP_TOPICS.filter((topic) => {
      const haystack = normalise(searchableText(topic));
      return words.every((word) => haystack.includes(word));
    });
  });

  /** Index: every keyword, A–Z, grouped by first letter. */
  protected readonly index = computed(() => {
    const entries: KeywordEntry[] = HELP_TOPICS.flatMap((topic) => topic.keywords.map((keyword) => ({ keyword, topic })));
    entries.sort((a, b) => a.keyword.localeCompare(b.keyword));
    const groups = new Map<string, KeywordEntry[]>();
    for (const entry of entries) {
      const letter = entry.keyword[0].toUpperCase();
      groups.set(letter, [...(groups.get(letter) ?? []), entry]);
    }
    return [...groups.entries()].map(([letter, items]) => ({ letter, items }));
  });

  /** Up to three other topics, linked at the end of a topic page. */
  protected readonly relatedTopics = computed(() => {
    const current = this.current();
    return current ? HELP_TOPICS.filter((topic) => topic.slug !== current.slug).slice(0, 3) : [];
  });
}

/** Lower case without accents: "Categoría" → "categoria" (NFD splits letters and accents, then the accents are removed). */
function normalise(text: string): string {
  return text
    .toLowerCase()
    .normalize('NFD')
    .replace(/[̀-ͯ]/g, '');
}

/** All the text of a topic that the search looks in: title, summary, keywords and every section. */
function searchableText(topic: HelpTopic): string {
  const sections = topic.sections.flatMap((section) => [
    section.heading ?? '',
    ...(section.paragraphs ?? []),
    ...(section.steps ?? []),
  ]);
  return [topic.title, topic.summary, ...topic.keywords, ...sections].join(' ');
}
