/*
 * Copyright © 2013 Sven Ruppert (contact@sven-ruppert.com)
 *
 * Licensed under the EUPL, Version 1.2 (the "Licence");
 * you may not use this file except in compliance with the Licence.
 * You may obtain a copy of the Licence at:
 *
 *     https://joinup.ec.europa.eu/software/page/eupl
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the Licence is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the Licence for the specific language governing permissions and
 * limitations under the Licence.
 */

package com.skadisquad.my.views.ui;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.AnchorTarget;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.RouterLink;

/**
 * Building blocks of the "Unabdingbar" design of skadisquad.com — rubric,
 * titles, sublines, gold-framed calls to action and text links. The look
 * lives in {@code themes/my-theme/styles.css} under the matching
 * {@code sq-*} class names.
 */
public final class Sq {

  public static final String WEBSITE_URL = "https://skadisquad.com/";
  public static final String PRIVACY_URL = "https://skadisquad.com/datenschutz/";
  public static final String IMPRINT_URL = "https://skadisquad.com/impressum/";

  public static final String CSS_WRAP = "sq-wrap";
  public static final String CSS_MUTED = "sq-muted";

  private Sq() {
  }

  /** Gold rubric with the 72 px line in front, e.g. "SKADISQUAD · BEWERBUNG". */
  public static Div rubric(String text) {
    Div rubric = new Div(text);
    rubric.addClassName("sq-rubric");
    return rubric;
  }

  /** Page title in Cinzel capitals. */
  public static H1 title(String text) {
    H1 title = new H1(text);
    title.addClassName("sq-title");
    return title;
  }

  /** Italic Cormorant subline in light gold. */
  public static Paragraph subline(String text) {
    Paragraph subline = new Paragraph(text);
    subline.addClassName("sq-subline");
    return subline;
  }

  /** Lead paragraph. */
  public static Paragraph lead(String text) {
    Paragraph lead = new Paragraph(text);
    lead.addClassName("sq-lead");
    return lead;
  }

  /** Muted body text. */
  public static Paragraph muted(String text) {
    Paragraph paragraph = new Paragraph(text);
    paragraph.addClassName(CSS_MUTED);
    return paragraph;
  }

  /** Small Cinzel label in gold, used as section heading in panels. */
  public static Div label(String text) {
    Div label = new Div(text);
    label.addClassName("sq-label");
    return label;
  }

  /** Gold-framed call to action that navigates inside the app. */
  public static RouterLink frameLink(String title, String sub,
                                     Class<? extends Component> target) {
    RouterLink link = new RouterLink(target);
    link.addClassName("sq-frame");
    Span titleSpan = new Span(title);
    titleSpan.addClassName("sq-frame__title");
    link.add(titleSpan);
    if (sub != null && !sub.isBlank()) {
      Span subSpan = new Span(sub);
      subSpan.addClassName("sq-frame__sub");
      link.add(subSpan);
    }
    return link;
  }

  /** Capitalized text link with a gold hairline underneath. */
  public static RouterLink textLink(String text, Class<? extends Component> target) {
    RouterLink link = new RouterLink(text, target);
    link.addClassName("sq-textlink");
    return link;
  }

  /** Link to a page of the public website, opened in a new tab. */
  public static Anchor external(String text, String url) {
    Anchor anchor = new Anchor(url, text, AnchorTarget.BLANK);
    anchor.getElement().setAttribute("rel", "noopener");
    return anchor;
  }

  /** The SkadiSquad logo (an image from the theme, set via CSS). */
  public static Div logo(String altText) {
    Div logo = new Div();
    logo.addClassName("sq-logo");
    logo.getElement().setAttribute("role", "img");
    logo.getElement().setAttribute("aria-label", altText);
    return logo;
  }
}
