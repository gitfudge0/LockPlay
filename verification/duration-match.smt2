; Prove the quotient/remainder matcher against the mathematical two-second window.
(set-logic QF_LIA)
(declare-const ms Int)
(declare-const sec Int)
(assert (and (> ms 0) (<= ms 9223372036854775807)))
(assert (and (>= sec (- 9223372036854775808)) (<= sec 9223372036854775807)))
(define-fun q () Int (div ms 1000))
(define-fun r () Int (mod ms 1000))
(define-fun window () Bool (<= (- q 2) sec (+ q 2)))
(define-fun delta () Int (+ (* (- q sec) 1000) r))
(define-fun reference () Bool (<= (- 2000) (- ms (* sec 1000)) 2000))
; Check the decision, and the intermediate bounds needed to use signed Long.
(assert (or (not (= reference (and window (<= (- 2000) delta 2000))))
            (< (- q 2) (- 9223372036854775808))
            (> (+ q 2) 9223372036854775807)
            (and window (not (<= (- 2000) delta 2999)))))
(check-sat) ; unsat
