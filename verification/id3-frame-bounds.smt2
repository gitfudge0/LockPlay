; Signed JVM Int arithmetic. A complete ten-byte frame header is already available.
(set-logic QF_BV)
(declare-const body (_ BitVec 32))
(declare-const pos (_ BitVec 32))
(declare-const size (_ BitVec 32))
(assert (bvsge body #x0000000a))
(assert (bvsle body #x01000000))
(assert (bvsge pos #x00000000))
(assert (bvsle pos (bvsub body #x0000000a)))
(assert (bvsgt size #x00000000))
(define-fun start () (_ BitVec 32) (bvadd pos #x0000000a))
(define-fun end () (_ BitVec 32) (bvadd start size))
; The mathematical end in 64 bits cannot wrap for these operands.
(define-fun exceeds () Bool
  (bvugt (bvadd ((_ zero_extend 32) start) ((_ zero_extend 32) size))
         ((_ zero_extend 32) body)))
(push)
(assert (bvsle end body))
(assert exceeds)
(check-sat) ; sat: old guard admits an oversized frame
(get-value (pos body size))
(pop)
(assert (not (= (bvsgt size (bvsub body start)) exceeds)))
(check-sat) ; unsat: replacement rejects exactly the oversized frames
