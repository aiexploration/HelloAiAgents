@R13 @wip
Feature: Step-by-step walkthrough of mistakes
  After a weekly test, a child can go through each question they got wrong or left unanswered, one
  step at a time: hints first, one at a time, then the worked solution (R13). The results list shows
  each mistake without the correct answer (R8, SCRUM-23); the correct answer appears only in the
  worked solution. Only the child and their own parent can see the walkthrough (N3). How hints and
  worked solutions are produced and approved is decided in SCRUM-44; a child never sees AI-drafted
  text a parent has not approved.

  Background:
    Given Sam's children are Aarav in Year 6 and Maya in Year 4
    And week 11 runs from Monday 9 November 2026
    And Sam has approved all 30 questions in Aarav's and Maya's week 11 drafts
    And Aarav's week 11 test was sent by Aarav on Tuesday 10 November 2026 at 17:20, with 28 of 30 answered
    And he skipped questions 3 and 18 and got questions 7 and 21 wrong
    And it is Tuesday 10 November 2026 at 17:30

  Rule: Aarav reviews his wrong and unanswered questions, hints first

    Background:
      Given Aarav has signed in on this device after Sam

    @ui
    Scenario: The results offer the walkthrough
      When Aarav opens his week 11 results
      Then he sees "Review mistakes (4 questions)"
      And he sees "Hints first, then the full explanation"

    @api @ui @decision
    Scenario: The walkthrough covers wrong and unanswered questions, in question order
      When Aarav opens the "Step-by-step walkthrough" for his week 11 test
      Then it goes through questions 3, 7, 18 and 21, in that order
      And questions 3 and 18 show "Not answered" in place of his answer

    @api @ui
    Scenario: Each mistake starts with the question, his answer and the first hint only
      Given question 7 has 2 hints
      When Aarav opens question 7 in his week 11 walkthrough
      Then he sees the question, his answer and hint 1 of 2
      And he does not see hint 2, the worked solution or the correct answer

    @api @ui
    Scenario: Hints come one at a time
      Given question 7 has 2 hints
      And Aarav is on hint 1 of 2 for question 7 in his week 11 walkthrough
      When Aarav asks for the next hint
      Then he sees hint 1 and hint 2
      And he does not see the worked solution or the correct answer

    @api @ui @decision
    Scenario: The worked solution, with the correct answer, comes after the last hint
      Given question 7 has 2 hints
      And Aarav has seen both hints for question 7 in his week 11 walkthrough
      When Aarav asks to see the solution
      Then he sees the worked solution step by step
      And it ends with the correct answer to question 7

    @api @decision
    Scenario: The solution cannot be opened before the hints have been seen
      Given question 7 has 2 hints
      And Aarav is on hint 1 of 2 for question 7 in his week 11 walkthrough
      When Aarav tries to see the solution to question 7
      Then he sees hint 2 instead
      And he does not see the worked solution or the correct answer

    @api @decision
    Scenario: Going through the walkthrough does not change the score or points
      Given Aarav has seen the worked solutions to questions 3, 7, 18 and 21
      When Aarav opens his week 11 results
      Then he sees "26 out of 30"
      And his week 11 points are the same as before he opened the walkthrough

    @api @ui @decision
    Scenario: A test with no mistakes has nothing to walk through
      Given Sam has approved all 30 questions in Aarav's week 12 draft
      And Aarav's week 12 test was sent by Aarav on Tuesday 17 November 2026 at 17:20, with 30 of 30 answered
      And all 30 of his week 12 answers were right
      And it is Tuesday 17 November 2026 at 17:30
      When Aarav opens his week 12 results
      Then he sees "No mistakes to review this week"
      And no walkthrough is offered

  Rule: Only Aarav and his parent can see Aarav's walkthrough

    Background:
      Given Zara from another family is in the group "Oakfield Friends" with Aarav
      And Priya is Zara's parent

    @api @ui @decision
    Scenario: Sam sees each of Aarav's mistakes with its hints and worked solution together
      Given Sam is signed in
      When Sam opens Aarav's week 11 walkthrough
      Then he sees questions 3, 7, 18 and 21, each with Aarav's answer, all its hints and the worked solution

    @api @ui @N3
    Scenario Outline: Nobody else can open Aarav's walkthrough
      Given <session>
      When <who> tries to open Aarav's week 11 walkthrough
      Then <who> sees the message "Results not found"
      And <who> does not see Aarav's answers, hints or worked solutions

      Examples:
        | who   | session                                     |
        | Maya  | Maya has signed in on this device after Sam |
        | Zara  | Zara has signed in on her family's device   |
        | Priya | Priya is signed in                          |

    @api
    Scenario: Seeing a walkthrough needs someone to be signed in
      Given nobody is signed in
      When someone tries to open Aarav's week 11 walkthrough
      Then they are asked to sign in
