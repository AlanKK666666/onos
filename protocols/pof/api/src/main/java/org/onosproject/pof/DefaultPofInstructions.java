/*
 * Copyright 2014-present Open Networking Laboratory
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.onosproject.pof;

import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.OFMatchX;
import org.onosproject.floodlightpof.protocol.action.OFAction;
import org.onosproject.floodlightpof.protocol.instruction.*;
import org.onosproject.net.flow.instructions.Instruction;
import org.onosproject.net.flow.instructions.Instruction.Type;
import org.onosproject.pof.PofInstruction;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

/**
 * Factory class for creating various traffic treatment instructions.
 */
public final class DefaultPofInstructions {

    private static final String SEPARATOR = ":";

    // Ban construction
    private DefaultPofInstructions() {}
    
    public static PofInstruction applyActions(List<OFAction> actions) {
        checkNotNull(actions, "actions cannot be null");
        return new PofInstructionApplyActions(actions);
    }
    
    
    /**
     *  apply actions Instruction.
     */
    public static final class PofInstructionApplyActions implements PofInstruction {

        private final OFInstructionApplyActions insApplyActions;

        private PofInstructionApplyActions(List<OFAction> actions) {
            this.insApplyActions = new OFInstructionApplyActions();
            this.insApplyActions.setActionNum((byte) actions.size());
            this.insApplyActions.setActionList(actions);
            short length = (short) 0;
            for(OFAction ac:actions) {
            	length += ac.getLength();
            }
            this.insApplyActions.setLength(length);
        }


      
        @Override
        public OFInstruction instruction() {
            return this.insApplyActions;
        }

        @Override
        public String toString() {
            return insApplyActions.toString();
        }

        @Override
		public int hashCode() {
			final int prime = 31;
			int result = 1;
			result = prime * result + ((insApplyActions == null) ? 0 : insApplyActions.hashCode());
			return result;
		}

        @Override
		public boolean equals(Object obj) {
			if (this == obj)
				return true;
			if (obj == null)
				return false;
			if (getClass() != obj.getClass())
				return false;
			PofInstructionApplyActions other = (PofInstructionApplyActions) obj;
			if (insApplyActions == null) {
				if (other.insApplyActions != null)
					return false;
			} else if (!insApplyActions.equals(other.insApplyActions))
				return false;
			return true;
		}


		@Override
		public Type type() {
			// TODO Auto-generated method stub
			return null;
		}
    }

 
    
}

